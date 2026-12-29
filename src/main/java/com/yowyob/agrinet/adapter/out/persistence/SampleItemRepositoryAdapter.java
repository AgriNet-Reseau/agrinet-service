package com.yowyob.agrinet.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.yowyob.agrinet.application.port.out.SampleItemRepositoryPort;
import com.yowyob.agrinet.domain.model.SampleItem;

@Repository
public class SampleItemRepositoryAdapter implements SampleItemRepositoryPort {
    private final SampleItemR2dbcRepository repository;
    private final R2dbcEntityTemplate template;

    public SampleItemRepositoryAdapter(SampleItemR2dbcRepository repository, R2dbcEntityTemplate template) {
        this.repository = repository;
        this.template = template;
    }

    /**
     * INSERT explicite. L'identifiant est créé par le domaine (SampleItem.create) avant l'écriture :
     * repository.save() verrait un @Id déjà renseigné, en déduirait que la ligne existe et ferait un
     * UPDATE qui ne touche aucune ligne — rien n'est enregistré, sans aucune erreur.
     * À reproduire pour toute entité dont l'identifiant est généré côté application.
     */
    @Override
    public Mono<SampleItem> save(SampleItem item) {
        return template.insert(toEntity(item)).map(this::toDomain);
    }

    @Override
    public Flux<SampleItem> findByTenantId(UUID tenantId) {
        return repository.findByTenantId(tenantId).map(this::toDomain);
    }

    private SampleItemEntity toEntity(SampleItem item) {
        return new SampleItemEntity(item.id(), item.tenantId(), item.name(), item.createdAt());
    }

    private SampleItem toDomain(SampleItemEntity entity) {
        return new SampleItem(entity.id(), entity.tenantId(), entity.name(), entity.createdAt());
    }
}

