package pe.edu.uls.tests_productos.domain.entity;

import java.time.LocalDate;
import java.util.Locale;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;

@Entity
public class Producto {

    public static final String TIPO_MANTENIMIENTO = "MANTENIMIENTO";
    public static final String TIPO_ACCESORIO = "ACCESORIO";

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sec_producto")
    @SequenceGenerator(name = "sec_producto", sequenceName = "sec_producto", allocationSize = 1)
    private int id;

    @Column(unique = true, nullable = false)
    private String codigo;

    private String nombre;
    private String descripcion;
    private String categoria;

    /**
     * Clasificación funcional en el negocio:
     * - MANTENIMIENTO (prefijo PDM, ej. PDM000001): insumos/repuestos consumidos en taller.
     * - ACCESORIO (prefijo ACAL, ej. ACAL000001): componentes complementarios alquilables con un equipo.
     */
    @Column(name = "tipo_uso", length = 30)
    private String tipoUso;

    private double precio;
    private int stock;
    private Integer estado;

    @jakarta.persistence.ManyToOne
    @jakarta.persistence.JoinColumn(name = "proveedor_id", nullable = true)
    private Proveedor proveedor;

    @CreationTimestamp
    @Column(name = "CREATED_DATE", updatable = false)
    private LocalDate createdDate;

    @UpdateTimestamp
    @Column(name = "UPDATED_DATE")
    private LocalDate updatedDate;

    public static String resolverTipoUso(String tipoExplicito, String codigo, String categoria) {
        if (tipoExplicito != null && !tipoExplicito.isBlank()) {
            String t = tipoExplicito.trim().toUpperCase(Locale.ROOT);
            if (t.equals("ACAL") || t.startsWith("ACCESORIO")) {
                return TIPO_ACCESORIO;
            }
            if (t.equals("PDM") || t.equals(TIPO_MANTENIMIENTO)) {
                return TIPO_MANTENIMIENTO;
            }
            return t;
        }
        String cod = codigo != null ? codigo.trim().toUpperCase(Locale.ROOT) : "";
        if (cod.startsWith("ACAL") || cod.startsWith("ACC")) {
            return TIPO_ACCESORIO;
        }
        if (cod.startsWith("PDM") || cod.startsWith("REP")) {
            return TIPO_MANTENIMIENTO;
        }
        String cat = categoria != null ? categoria.trim().toLowerCase(Locale.ROOT) : "";
        if (cat.contains("accesorio") || cat.contains("tablero") || cat.contains("tanque")
                || cat.contains("remolque") || cat.contains("cable") || cat.contains("distribuci")
                || cat.contains("seguridad")) {
            return TIPO_ACCESORIO;
        }
        return TIPO_MANTENIMIENTO;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getTipoUso() {
        return resolverTipoUso(this.tipoUso, this.codigo, this.categoria);
    }

    public void setTipoUso(String tipoUso) {
        this.tipoUso = tipoUso;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public Integer getEstado() {
        return estado;
    }

    public void setEstado(Integer estado) {
        this.estado = estado;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public LocalDate getUpdatedDate() {
        return updatedDate;
    }
}
