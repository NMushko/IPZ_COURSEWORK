package com.coursework.stockkeeper.service;

import com.coursework.stockkeeper.dto.ComponentRequest;
import com.coursework.stockkeeper.entity.Component;

import java.util.List;

public interface ComponentService {

    Component createComponent(ComponentRequest request);

    Component updateComponent(Long componentId, ComponentRequest request);

    void deleteComponent(Long componentId);

    Component getComponentById(Long componentId);

    List<Component> getAllComponents();
}
