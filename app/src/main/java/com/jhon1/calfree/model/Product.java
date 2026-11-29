package com.jhon1.calfree.model;

/** Producto envasado leído por código de barras. Valores por 100 g. */
public class Product {

    public String code = "";
    public String name = "";
    public String brand = "";
    public double kcal100;
    public double protein100;
    public double carbs100;
    public double fats100;
    public double fiber100;
    public double sugar100;
    /** Sodio en mg por 100 g. */
    public double sodium100;
    /** Gramos de una porción sugerida; 0 si el producto no la informa. */
    public double serving;

    public String title() {
        if (brand.isEmpty() || name.toLowerCase().contains(brand.toLowerCase())) {
            return name;
        }
        return name + " · " + brand;
    }
}
