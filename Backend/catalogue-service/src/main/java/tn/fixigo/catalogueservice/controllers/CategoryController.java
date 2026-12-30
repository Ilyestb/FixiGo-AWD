package tn.fixigo.catalogueservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fixigo.catalogueservice.dto.Dtos.*;
import tn.fixigo.catalogueservice.entities.Category;
import tn.fixigo.catalogueservice.exceptions.GlobalExceptionHandler.NotFoundException;
import tn.fixigo.catalogueservice.repositories.CategoryRepository;

import tn.fixigo.catalogueservice.repositories.ServiceOfferRepository;
import tn.fixigo.catalogueservice.exceptions.GlobalExceptionHandler.ConflictException;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryRepository repo;
    private final ServiceOfferRepository offers;

    private String uniqueName(String input, UUID currentId) {
        String name = input.strip();
        if (repo.findByNameIgnoreCase(name).filter(c -> !c.getId().equals(currentId)).isPresent()) {
            throw new ConflictException("Une catégorie porte déjà ce nom.");
        }
        return name;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return repo.findAll().stream().map(CategoryResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CategoryResponse get(@PathVariable UUID id) {
        return CategoryResponse.from(find(id));
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest r) {
        Category c = repo.save(Category.builder().name(uniqueName(r.name(), null)).description(r.description()).build());
        return ResponseEntity.created(URI.create("/api/categories/" + c.getId())).body(CategoryResponse.from(c));
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable UUID id, @Valid @RequestBody CategoryRequest r) {
        Category c = find(id);
        c.setName(uniqueName(r.name(), id));
        c.setDescription(r.description());
        return CategoryResponse.from(repo.save(c));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        Category category = find(id);
        if (offers.existsByCategory_Id(id)) {
            throw new ConflictException("Cette catégorie est utilisée. Réaffectez ses offres avant de la supprimer.");
        }
        repo.delete(category);
    }

    private Category find(UUID id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Categorie introuvable : " + id));
    }
}
