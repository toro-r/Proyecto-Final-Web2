package com.finanz.service;

import com.finanz.dto.CategoryDtos.CategoryRequest;
import com.finanz.dto.CategoryDtos.CategoryResponse;
import com.finanz.entity.Category;
import com.finanz.entity.User;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.BudgetRepository;
import com.finanz.repository.CategoryRepository;
import com.finanz.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private static final String DEFAULT_COLOR = "#6B7280";

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final UserService userService;

    public CategoryService(CategoryRepository categoryRepository, TransactionRepository transactionRepository,
                           BudgetRepository budgetRepository, UserService userService) {
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.userService = userService;
    }

    // ---------- Usuario: categorías base + personales ----------

    @Transactional(readOnly = true)
    public List<CategoryResponse> listForUser(Long userId, TransactionType tipo) {
        return categoryRepository.findVisibleForUser(userId).stream()
                .filter(c -> tipo == null || c.getTipo() == tipo)
                .map(CategoryResponse::from)
                .toList();
    }

    /** Devuelve una categoría que el usuario puede usar (base o propia); si no, 404. */
    @Transactional(readOnly = true)
    public Category getUsable(Long userId, Long categoryId) {
        Category c = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
        if (!c.isEsDefault() && (c.getUser() == null || !c.getUser().getId().equals(userId))) {
            throw new ResourceNotFoundException("Categoría no encontrada");
        }
        return c;
    }

    @Transactional
    public CategoryResponse createPersonal(Long userId, CategoryRequest req) {
        String nombre = req.nombre().trim();
        ensureNameAvailableForUser(userId, nombre);
        User user = userService.getEntity(userId);
        Category c = new Category(nombre, req.tipo(), false, colorOrDefault(req.color()));
        c.setUser(user);
        return CategoryResponse.from(categoryRepository.save(c));
    }

    @Transactional
    public CategoryResponse updatePersonal(Long userId, Long id, CategoryRequest req) {
        Category c = getOwnedPersonal(userId, id);
        String nombre = req.nombre().trim();
        if (!c.getNombre().equalsIgnoreCase(nombre)) {
            ensureNameAvailableForUser(userId, nombre);
        }
        applyChanges(c, nombre, req);
        return CategoryResponse.from(c);
    }

    @Transactional
    public void deletePersonal(Long userId, Long id) {
        Category c = getOwnedPersonal(userId, id);
        ensureNotInUse(c);
        categoryRepository.delete(c);
    }

    // ---------- Administrador: categorías base ----------

    @Transactional(readOnly = true)
    public List<CategoryResponse> listDefaults() {
        return categoryRepository.findByEsDefaultTrueOrderByTipoAscNombreAsc().stream()
                .map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse createDefault(CategoryRequest req) {
        String nombre = req.nombre().trim();
        if (categoryRepository.existsByEsDefaultTrueAndNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una categoría base con ese nombre", HttpStatus.CONFLICT);
        }
        return CategoryResponse.from(categoryRepository.save(
                new Category(nombre, req.tipo(), true, colorOrDefault(req.color()))));
    }

    @Transactional
    public CategoryResponse updateDefault(Long id, CategoryRequest req) {
        Category c = getDefault(id);
        String nombre = req.nombre().trim();
        if (!c.getNombre().equalsIgnoreCase(nombre) && categoryRepository.existsByEsDefaultTrueAndNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una categoría base con ese nombre", HttpStatus.CONFLICT);
        }
        applyChanges(c, nombre, req);
        return CategoryResponse.from(c);
    }

    @Transactional
    public void deleteDefault(Long id) {
        Category c = getDefault(id);
        ensureNotInUse(c);
        categoryRepository.delete(c);
    }

    // ---------- Auxiliares ----------

    private void applyChanges(Category c, String nombre, CategoryRequest req) {
        if (c.getTipo() != req.tipo() && transactionRepository.existsByCategoryId(c.getId())) {
            throw new BusinessException("No puedes cambiar el tipo de una categoría que ya tiene movimientos");
        }
        c.setNombre(nombre);
        c.setTipo(req.tipo());
        c.setColor(colorOrDefault(req.color()));
    }

    private Category getOwnedPersonal(Long userId, Long id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
        if (c.isEsDefault()) {
            throw new BusinessException("Las categorías base solo las puede modificar el administrador", HttpStatus.FORBIDDEN);
        }
        if (c.getUser() == null || !c.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Categoría no encontrada");
        }
        return c;
    }

    private Category getDefault(Long id) {
        return categoryRepository.findById(id).filter(Category::isEsDefault)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría base no encontrada"));
    }

    private void ensureNameAvailableForUser(Long userId, String nombre) {
        if (categoryRepository.existsByEsDefaultTrueAndNombreIgnoreCase(nombre)
                || categoryRepository.existsByUserIdAndNombreIgnoreCase(userId, nombre)) {
            throw new BusinessException("Ya tienes una categoría con ese nombre", HttpStatus.CONFLICT);
        }
    }

    private void ensureNotInUse(Category c) {
        if (transactionRepository.existsByCategoryId(c.getId()) || budgetRepository.existsByCategoryId(c.getId())) {
            throw new BusinessException("La categoría está en uso por movimientos o presupuestos y no se puede eliminar",
                    HttpStatus.CONFLICT);
        }
    }

    private static String colorOrDefault(String color) {
        return (color == null || color.isBlank()) ? DEFAULT_COLOR : color.toUpperCase();
    }
}
