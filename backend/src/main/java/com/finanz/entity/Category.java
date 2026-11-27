package com.finanz.entity;

import com.finanz.entity.enums.TransactionType;
import jakarta.persistence.*;

/**
 * Categoría de movimientos. Las categorías base (esDefault = true) las gestiona el administrador
 * y no tienen dueño; las personales pertenecen a un usuario.
 */
@Entity
@Table(name = "categories", indexes = @Index(name = "idx_categories_user", columnList = "user_id"))
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionType tipo;

    @Column(name = "es_default", nullable = false)
    private boolean esDefault;

    @Column(length = 7)
    private String color;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    public Category() {}

    public Category(String nombre, TransactionType tipo, boolean esDefault, String color) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.esDefault = esDefault;
        this.color = color;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public TransactionType getTipo() { return tipo; }
    public void setTipo(TransactionType tipo) { this.tipo = tipo; }
    public boolean isEsDefault() { return esDefault; }
    public void setEsDefault(boolean esDefault) { this.esDefault = esDefault; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
