package com.coursework.stockkeeper.config;

import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.entity.ProductComponent;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import com.coursework.stockkeeper.entity.Role;
import com.coursework.stockkeeper.entity.RoleName;
import com.coursework.stockkeeper.entity.UserAccount;
import com.coursework.stockkeeper.repository.RoleRepository;
import com.coursework.stockkeeper.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initializeData(
            RoleRepository roleRepository,
            UserAccountRepository userAccountRepository,
            CategoryRepository categoryRepository,
            ComponentRepository componentRepository,
            ProductRepository productRepository,
            PasswordEncoder passwordEncoder,
            StorageProperties storageProperties,
            @Value("${stockkeeper.security.default-admin.username}") String defaultAdminUsername,
            @Value("${stockkeeper.security.default-admin.password}") String defaultAdminPassword,
            @Value("${stockkeeper.security.default-admin.full-name}") String defaultAdminFullName,
            @Value("${stockkeeper.security.default-manager.username}") String defaultManagerUsername,
            @Value("${stockkeeper.security.default-manager.password}") String defaultManagerPassword,
            @Value("${stockkeeper.security.default-manager.full-name}") String defaultManagerFullName,
            @Value("${stockkeeper.security.default-seller.username}") String defaultSellerUsername,
            @Value("${stockkeeper.security.default-seller.password}") String defaultSellerPassword,
            @Value("${stockkeeper.security.default-seller.full-name}") String defaultSellerFullName
    ) {
        return args -> {
            createUploadDirectory(storageProperties.getProductImagesDir());
            createSampleDataDirectory();
            createRoles(roleRepository);
            createDefaultUser(userAccountRepository, roleRepository, passwordEncoder,
                    defaultAdminUsername, defaultAdminPassword, defaultAdminFullName);
            createDefaultUser(userAccountRepository, roleRepository, passwordEncoder,
                    defaultManagerUsername, defaultManagerPassword, defaultManagerFullName, RoleName.MANAGER);
            createDefaultUser(userAccountRepository, roleRepository, passwordEncoder,
                    defaultSellerUsername, defaultSellerPassword, defaultSellerFullName, RoleName.SELLER);
            createDemoCatalogIfNeeded(categoryRepository, componentRepository, productRepository);
            createSampleCsvFiles();
        };
    }

    private void createUploadDirectory(String directoryPath) throws IOException {
        Files.createDirectories(Path.of(directoryPath));
    }

    private void createSampleDataDirectory() throws IOException {
        Files.createDirectories(Path.of("data", "samples"));
    }

    private void createRoles(RoleRepository roleRepository) {
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName)));
        }
    }

    private void createDefaultUser(
            UserAccountRepository userAccountRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            String username,
            String password,
            String fullName,
            RoleName... assignedRoles
    ) {
        EnumSet<RoleName> roleNames = assignedRoles.length == 0
                ? EnumSet.of(RoleName.ADMIN)
                : EnumSet.copyOf(Set.of(assignedRoles));

        Set<Role> roles = roleNames.stream()
                .map(roleName -> roleRepository.findByName(roleName).orElseThrow())
                .collect(Collectors.toSet());

        UserAccount userAccount = userAccountRepository.findByUsername(username)
                .orElseGet(UserAccount::new);

        userAccount.setUsername(username);
        userAccount.setFullName(normalizeFullName(userAccount.getFullName(), fullName));
        userAccount.setEnabled(true);
        userAccount.setRoles(roles);
        updatePasswordIfNeeded(userAccount, password, passwordEncoder);

        userAccountRepository.save(userAccount);
    }

    private void updatePasswordIfNeeded(UserAccount userAccount, String rawPassword, PasswordEncoder passwordEncoder) {
        if (userAccount.getPassword() == null || !passwordEncoder.matches(rawPassword, userAccount.getPassword())) {
            userAccount.setPassword(passwordEncoder.encode(rawPassword));
        }
    }

    private String normalizeFullName(String existingFullName, String expectedFullName) {
        if (existingFullName == null || existingFullName.isBlank()) {
            return expectedFullName;
        }

        String repaired = repairMojibake(existingFullName);
        return expectedFullName.equals(repaired) ? expectedFullName : repaired;
    }

    private String repairMojibake(String value) {
        if (value == null || !(value.contains("Ð") || value.contains("Ñ"))) {
            return value;
        }

        return new String(value.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }

    private void createDemoCatalogIfNeeded(
            CategoryRepository categoryRepository,
            ComponentRepository componentRepository,
            ProductRepository productRepository
    ) {
        if (productRepository.count() > 0) {
            return;
        }

        Category electronics = saveCategory(categoryRepository, "Електроніка", "Побутова та портативна техніка.");
        Category furniture = saveCategory(categoryRepository, "Меблі", "Позиції для офісного та домашнього простору.");
        Category peripherals = saveCategory(categoryRepository, "Периферія", "Допоміжні пристрої для комп'ютерної техніки.");

        Component battery = saveComponent(componentRepository, "Акумулятор", "Джерело автономного живлення.");
        Component speaker = saveComponent(componentRepository, "Динамік", "Акустичний елемент відтворення звуку.");
        Component display = saveComponent(componentRepository, "Дисплей", "Екран для відображення інформації.");
        Component frame = saveComponent(componentRepository, "Каркас", "Несуча конструкція виробу.");
        Component sensor = saveComponent(componentRepository, "Сенсор", "Елемент керування або зчитування.");
        Component keyboard = saveComponent(componentRepository, "Клавіатурний блок", "Блок введення даних.");

        saveProduct(productRepository, "Портативна колонка", "PRD-001", "Аудіопристрій для мобільного використання.",
                new BigDecimal("1999.99"), electronics, List.of(battery, speaker));
        saveProduct(productRepository, "Планшет", "PRD-002", "Портативний пристрій для роботи та мультимедіа.",
                new BigDecimal("12500.00"), electronics, List.of(battery, display, sensor));
        saveProduct(productRepository, "Офісний стілець", "PRD-003", "Модель для робочого місця з м'яким сидінням.",
                new BigDecimal("4200.00"), furniture, List.of(frame));
        saveProduct(productRepository, "Ігрова клавіатура", "PRD-004", "Периферійний пристрій з повнорозмірною розкладкою.",
                new BigDecimal("2890.00"), peripherals, List.of(keyboard, sensor));
    }

    private Category saveCategory(CategoryRepository categoryRepository, String name, String description) {
        return categoryRepository.findByName(name).orElseGet(() -> {
            Category category = new Category();
            category.setName(name);
            category.setDescription(description);
            return categoryRepository.save(category);
        });
    }

    private Component saveComponent(ComponentRepository componentRepository, String name, String description) {
        return componentRepository.findByName(name).orElseGet(() -> {
            Component component = new Component();
            component.setName(name);
            component.setDescription(description);
            return componentRepository.save(component);
        });
    }

    private void saveProduct(
            ProductRepository productRepository,
            String name,
            String code,
            String description,
            BigDecimal price,
            Category category,
            List<Component> components
    ) {
        if (productRepository.existsByCode(code)) {
            return;
        }

        Product product = new Product();
        product.setName(name);
        product.setCode(code);
        product.setDescription(description);
        product.setPrice(price);
        product.setCategory(category);

        for (Component component : components) {
            ProductComponent productComponent = new ProductComponent();
            productComponent.setComponent(component);
            productComponent.setQuantity(BigDecimal.ONE);
            product.addProductComponent(productComponent);
        }

        productRepository.save(product);
    }

    private void createSampleCsvFiles() throws IOException {
        Map<String, String> sampleFiles = new LinkedHashMap<>();
        sampleFiles.put("products-import-sample.csv", """
                name,code,category,description,price,components,imagePath
                Смарт-годинник,PRD-100,Електроніка,Пристрій для сповіщень і фітнесу,7999.00,Акумулятор|Дисплей|Сенсор,/uploads/products/smart-watch.jpg
                Комп'ютерна миша,PRD-101,Периферія,Компактний пристрій керування,650.00,Сенсор,/uploads/products/mouse.jpg
                Журнальний столик,PRD-102,Меблі,Невеликий столик для зони очікування,3100.00,Каркас,/uploads/products/coffee-table.jpg
                """);
        sampleFiles.put("products-import-invalid.csv", """
                name,code,category,description,price,components,imagePath
                Тестовий товар,PRD-200,Електроніка,Запис для перевірки,0,Акумулятор,
                Дубльований код,PRD-200,Електроніка,Другий запис із тим самим кодом,1200.00,Акумулятор,
                Без категорії,PRD-201,,Некоректний запис,1500.00,Сенсор,
                """);

        for (Map.Entry<String, String> entry : sampleFiles.entrySet()) {
            Files.writeString(
                    Path.of("data", "samples", entry.getKey()),
                    entry.getValue(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        }
    }
}
