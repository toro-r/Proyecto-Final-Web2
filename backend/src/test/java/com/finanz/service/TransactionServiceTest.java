package com.finanz.service;

import com.finanz.dto.TransactionDtos.TransactionRequest;
import com.finanz.entity.Category;
import com.finanz.entity.Transaction;
import com.finanz.entity.User;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock CategoryService categoryService;
    @Mock UserService userService;
    @InjectMocks TransactionService service;

    private User user;
    private Category alimentacion;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        alimentacion = new Category("Alimentación", TransactionType.GASTO, true, "#F97316");
        alimentacion.setId(10L);
    }

    @Test
    void createsExpenseWithTwoDecimalScale() {
        when(userService.getEntity(1L)).thenReturn(user);
        when(categoryService.getUsable(1L, 10L)).thenReturn(alimentacion);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.create(1L, new TransactionRequest(TransactionType.GASTO, new BigDecimal("12500.5"),
                LocalDate.now(), 10L, "  Almuerzo  "));

        assertThat(res.monto()).isEqualByComparingTo("12500.50");
        assertThat(res.monto().scale()).isEqualTo(2);
        assertThat(res.descripcion()).isEqualTo("Almuerzo");
        assertThat(res.categoryNombre()).isEqualTo("Alimentación");
    }

    @Test
    void rejectsCategoryWithDifferentType() {
        when(userService.getEntity(1L)).thenReturn(user);
        when(categoryService.getUsable(1L, 10L)).thenReturn(alimentacion);

        var req = new TransactionRequest(TransactionType.INGRESO, new BigDecimal("1000"), LocalDate.now(), 10L, null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("es de tipo GASTO");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsNonPositiveAmount() {
        when(userService.getEntity(1L)).thenReturn(user);
        var req = new TransactionRequest(TransactionType.GASTO, BigDecimal.ZERO, LocalDate.now(), 10L, null);

        assertThatThrownBy(() -> service.create(1L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("mayor que cero");
    }

    @Test
    void cannotUpdateMovementOfAnotherUser() {
        when(transactionRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
        var req = new TransactionRequest(TransactionType.GASTO, BigDecimal.TEN, LocalDate.now(), 10L, null);

        assertThatThrownBy(() -> service.update(1L, 99L, req)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectsInvertedDateRangeInFilters() {
        assertThatThrownBy(() -> service.list(1L, LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1), null, null, null))
                .isInstanceOf(BusinessException.class);
    }
}
