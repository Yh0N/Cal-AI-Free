package com.jhon1.calfree.model;

/**
 * Puntuación de salud de una comida (0 a 10).
 *
 * <p>Compara cada comida contra un tercio de la meta diaria, que es lo que
 * correspondería a un plato principal. Es una estimación orientativa, no un
 * consejo médico.
 */
public final class HealthScore {

    /** Resultado con el puntaje y una explicación corta. */
    public static final class Result {
        public final int score;
        public final String hint;

        Result(int score, String hint) {
            this.score = score;
            this.hint = hint;
        }
    }

    private HealthScore() {
    }

    public static Result forMeal(double kcal, double protein, double fiber, double sugar,
                                 double sodium, double kcalGoal, double proteinGoal,
                                 double fiberGoal, double sugarGoal, double sodiumGoal) {
        if (kcal <= 0) {
            return new Result(0, "No hay datos suficientes para puntuar esta comida.");
        }

        double third = 1d / 3d;
        boolean lowProtein = protein < proteinGoal * third * 0.8;
        boolean lowFiber = fiber < fiberGoal * third * 0.5;
        boolean highSugar = sugar > sugarGoal * third;
        boolean highSodium = sodium > sodiumGoal * third;
        boolean heavy = kcal > kcalGoal * third * 1.5;

        int score = 10;
        if (lowProtein) {
            score -= 3;
        }
        if (lowFiber) {
            score -= 2;
        }
        if (highSugar) {
            score -= 2;
        }
        if (highSodium) {
            score -= 2;
        }
        if (heavy) {
            score -= 2;
        }
        score = Math.max(1, score);

        StringBuilder hint = new StringBuilder();
        if (!lowProtein && !lowFiber && !highSugar && !highSodium && !heavy) {
            hint.append("Balanceada: buena proteína y sin excesos.");
        } else {
            if (lowProtein) {
                hint.append("Le falta proteína. ");
            }
            if (lowFiber) {
                hint.append("Poca fibra: sumá fruta o verdura. ");
            }
            if (highSugar) {
                hint.append("Bastante azúcar. ");
            }
            if (highSodium) {
                hint.append("Mucho sodio: ojo con la sal. ");
            }
            if (heavy) {
                hint.append("Es una porción grande. ");
            }
        }

        return new Result(score, hint.toString().trim());
    }
}
