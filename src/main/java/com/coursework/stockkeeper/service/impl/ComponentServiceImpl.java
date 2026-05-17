package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.ComponentRequest;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.InvalidOperationException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ProductComponentRepository;
import com.coursework.stockkeeper.service.ComponentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Sort;

@Service
@Transactional
public class ComponentServiceImpl implements ComponentService {

    private final ComponentRepository componentRepository;
    private final ProductComponentRepository productComponentRepository;

    public ComponentServiceImpl(
            ComponentRepository componentRepository,
            ProductComponentRepository productComponentRepository
    ) {
        this.componentRepository = componentRepository;
        this.productComponentRepository = productComponentRepository;
    }

    @Override
    public Component createComponent(ComponentRequest request) {
        validateComponentRequest(request);

        Component component = new Component();
        component.setName(request.name().trim());
        component.setDescription(normalizeText(request.description()));

        return componentRepository.save(component);
    }

    @Override
    public Component updateComponent(Long componentId, ComponentRequest request) {
        validateComponentRequest(request);

        Component component = getComponentById(componentId);
        component.setName(request.name().trim());
        component.setDescription(normalizeText(request.description()));

        return componentRepository.save(component);
    }

    @Override
    public void deleteComponent(Long componentId) {
        Component component = getComponentById(componentId);
        long usageCount = productComponentRepository.countByComponent_Id(componentId);
        if (usageCount > 0) {
            throw new InvalidOperationException("Компонент не можна видалити, якщо він використовується в товарах.");
        }

        componentRepository.delete(component);
    }

    @Override
    @Transactional(readOnly = true)
    public Component getComponentById(Long componentId) {
        return componentRepository.findById(componentId)
                .orElseThrow(() -> new EntityNotFoundException("Компонент не знайдено."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Component> getAllComponents() {
        return componentRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    private void validateComponentRequest(ComponentRequest request) {
        if (request == null) {
            throw new ServiceValidationException("Дані компонента відсутні.");
        }

        if (isBlank(request.name())) {
            throw new ServiceValidationException("Назва компонента є обов'язковою.");
        }
    }

    private String normalizeText(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
