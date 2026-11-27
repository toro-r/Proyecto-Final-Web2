package com.finanz.service;

import com.finanz.dto.TransactionDtos.TransactionRequest;
import com.finanz.dto.TransactionDtos.TransactionResponse;
import com.finanz.entity.Category;
import com.finanz.entity.Transaction;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.TransactionRepository;
import com.finanz.util.MoneyUtils;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final UserService userService;

    public TransactionService(TransactionRepository transactionRepository, CategoryService categoryService,
                              UserService userService) {
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(Long userId, LocalDate desde, LocalDate hasta, TransactionType tipo,
                                          Long categoryId, String texto) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new BusinessException("La fecha inicial no puede ser posterior a la final");
        }
        // Privacidad: el filtro por usuario siempre se aplica.
        Specification<Transaction> spec = (root, q, cb) -> cb.equal(root.get("user").get("id"), userId);
        if (desde != null) spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("fecha"), desde));
        if (hasta != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("fecha"), hasta));
        if (tipo != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("tipo"), tipo));
        if (categoryId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        if (texto != null && !texto.isBlank()) {
            String like = "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("descripcion")), like));
        }
        return transactionRepository.findAll(spec, Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")))
                .stream().map(TransactionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(Long userId, Long id) {
        return TransactionResponse.from(getOwned(userId, id));
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest req) {
        Transaction t = new Transaction();
        t.setUser(userService.getEntity(userId));
        apply(userId, t, req);
        return TransactionResponse.from(transactionRepository.save(t));
    }

    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest req) {
        Transaction t = getOwned(userId, id);
        apply(userId, t, req);
        return TransactionResponse.from(t);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        transactionRepository.delete(getOwned(userId, id));
    }

    private Transaction getOwned(Long userId, Long id) {
        return transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento no encontrado"));
    }

    private void apply(Long userId, Transaction t, TransactionRequest req) {
        if (req.monto().signum() <= 0) {
            throw new BusinessException("El monto debe ser mayor que cero");
        }
        Category category = categoryService.getUsable(userId, req.categoryId());
        if (category.getTipo() != req.tipo()) {
            throw new BusinessException("La categoría '" + category.getNombre() + "' es de tipo "
                    + category.getTipo() + " y el movimiento es " + req.tipo());
        }
        t.setTipo(req.tipo());
        t.setMonto(MoneyUtils.scale(req.monto()));
        t.setFecha(req.fecha());
        t.setCategory(category);
        t.setDescripcion(req.descripcion() == null ? null : req.descripcion().trim());
    }
}
