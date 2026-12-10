package com.coworkhub.catalog;

import java.util.List;

import com.coworkhub.reservation.BookingException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

@Transactional
public abstract class CatalogController<E, I, O> {

    private final JpaRepository<E, Long> repository;

    protected CatalogController(JpaRepository<E, Long> repository) {
        this.repository = repository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<O> list() {
        return repository.findAll(Sort.by("id")).stream().map(this::view).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public O get(@PathVariable @Positive long id) {
        return view(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public O create(@Valid @RequestBody I input) {
        return view(repository.save(newEntity(input)));
    }

    @PutMapping("/{id}")
    public O update(@PathVariable @Positive long id, @Valid @RequestBody I input) {
        E entity = find(id);
        assign(entity, input);
        return view(entity);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        repository.delete(find(id));
        repository.flush();
    }

    private E find(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookingException("NO_ENCONTRADO", "El recurso no existe"));
    }

    protected abstract E newEntity(I input);

    protected abstract void assign(E entity, I input);

    protected abstract O view(E entity);
}
