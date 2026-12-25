package ru.reservio.entity;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/** Составной ключ строки: шаблон или визит и один ресурс. */
@Embeddable
public class ResourceLineId implements Serializable {
    private Long ownerId;
    private Long resourceId;

    @Override
    public boolean equals(Object other) {
        return other instanceof ResourceLineId key && Objects.equals(ownerId, key.ownerId)
            && Objects.equals(resourceId, key.resourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ownerId, resourceId);
    }
}
