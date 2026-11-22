package com.jhon1.calfree.model;

import java.util.ArrayList;
import java.util.List;

/** Resultado de analizar una comida: totales + lista de alimentos. */
public class Food {

    public String name = "Comida";
    public double portion;
    public double kcal;
    public double protein;
    public double carbs;
    public double fats;
    public double fiber;
    public double sugar;
    public double sodium;
    public String confidence = "";
    public int ingredientCount;
    /** Ruta local de la foto que se guardó para mostrar en "Subido recientemente". */
    public String photoPath = "";

    public final List<Ingredient> ingredients = new ArrayList<>();
    public final List<String> assumptions = new ArrayList<>();
}
