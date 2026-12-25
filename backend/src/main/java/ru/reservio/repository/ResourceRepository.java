package ru.reservio.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import ru.reservio.dto.ResourceView;
import ru.reservio.entity.Resource;

public interface ResourceRepository extends Repository<Resource, Long> {
    @Query("""
        select new ru.reservio.dto.ResourceView(r,
            case when exists (select u from ResourceUsage u where u.resource = r)
                   or exists (select n from ResourceNorm n where n.resource = r)
                 then true else false end)
        from Resource r where r.enterprise.id = :company and (:id is null or r.id = :id)
        order by r.id
        """)
    List<ResourceView> views(long company, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Resource r where r.enterprise.id = :company and r.id in :ids order by r.id")
    List<Resource> lockRows(long company, Set<Long> ids);

    Resource save(Resource resource);
    void delete(Resource resource);
}
