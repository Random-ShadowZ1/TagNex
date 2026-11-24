package model;

public class TollRate {

    private final String plazaId;
    private final String category;
    private final long amountPaise;

    public TollRate(
            String plazaId,
            String category,
            long amountPaise) {

        if (plazaId == null
                || plazaId.trim().isEmpty()) {

            throw new InvalidInputException(
                    "Plaza ID cannot be empty"
            );
        }

        if (!plazaId.trim()
                .matches("[A-Za-z0-9-]{1,40}")) {

            throw new InvalidInputException(
                    "Invalid Plaza ID"
            );
        }

        if (category == null
                || category.trim().isEmpty()) {

            throw new InvalidInputException(
                    "Category cannot be empty"
            );
        }

        category =
                category.trim()
                        .toUpperCase();

        if (!category.equals("CAR")
                && !category.equals("BUS")
                && !category.equals("TRUCK")) {

            throw new InvalidInputException(
                    "Invalid vehicle category"
            );
        }

        if (amountPaise <= 0) {

            throw new InvalidInputException(
                    "Toll amount must be positive"
            );
        }

        this.plazaId =
                plazaId.trim()
                        .toUpperCase();

        this.category =
                category;

        this.amountPaise =
                amountPaise;
    }

    public String getPlazaId() {
        return plazaId;
    }

    public String getCategory() {
        return category;
    }

    public long getAmountPaise() {
        return amountPaise;
    }

    @Override
    public String toString() {

        return "TollRate{"
                + "plazaId='"
                + plazaId
                + '\''
                + ", category='"
                + category
                + '\''
                + ", amount="
                + Money.format(
                        amountPaise
                )
                + '}';
    }
}