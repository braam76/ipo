package ru.reservio.dto;

import ru.reservio.entity.Resource;

public record ResourceView(long id, String name, String kind, String unit, boolean archived, boolean used) {
    public ResourceView(Resource item, boolean used) {
        this(item.getId(), item.getName(), item.getKind(), item.getUnit(), item.isArchived(), used);
    }
}
