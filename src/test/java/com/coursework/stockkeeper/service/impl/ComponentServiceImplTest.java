package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.ComponentRequest;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ProductComponentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComponentServiceImplTest {

    @Mock
    private ComponentRepository componentRepository;
    @Mock
    private ProductComponentRepository productComponentRepository;

    @InjectMocks
    private ComponentServiceImpl componentService;

    @Test
    void shouldCreateComponent() {
        Component component = new Component();
        component.setName("Акумулятор");
        when(componentRepository.save(any(Component.class))).thenReturn(component);

        Component saved = componentService.createComponent(new ComponentRequest("Акумулятор", "Опис"));

        assertEquals("Акумулятор", saved.getName());
    }

    @Test
    void shouldUpdateComponent() {
        Component component = new Component();
        component.setName("Старий компонент");
        setId(component, 1L);

        when(componentRepository.findById(1L)).thenReturn(Optional.of(component));
        when(componentRepository.save(any(Component.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Component updated = componentService.updateComponent(1L, new ComponentRequest("Акумулятор", "Опис"));

        assertEquals("Акумулятор", updated.getName());
    }

    @Test
    void shouldDeleteComponent() {
        Component component = new Component();
        component.setName("Акумулятор");
        setId(component, 1L);

        when(componentRepository.findById(1L)).thenReturn(Optional.of(component));
        when(productComponentRepository.countByComponent_Id(1L)).thenReturn(0L);
        doNothing().when(componentRepository).delete(component);

        assertDoesNotThrow(() -> componentService.deleteComponent(1L));
        verify(componentRepository).delete(component);
    }

    @Test
    void shouldThrowWhenComponentNotFound() {
        when(componentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> componentService.getComponentById(99L));
    }

    private void setId(Object target, Long id) {
        try {
            var field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
