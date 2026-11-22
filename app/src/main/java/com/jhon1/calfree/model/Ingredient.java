package com.jhon1.calfree.model;

/** Un alimento individual detectado en la foto (o agregado a mano). */
public class Ingredient {

    public String name = "";
    public int grams;
    public double kcal;

    public Ingredient() {
    }

    public Ingredient(String name, int grams, double kcal) {
        this.name = name;
        this.grams = grams;
        this.kcal = kcal;
    }
}
