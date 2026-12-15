
package model;

import java.util.Locale;

public class TollRequest {
    private final String passageId;
    private final String tagId;
    private final String plazaId;
    private final String laneId;

    public TollRequest(String passageId, String tagId,
                       String plazaId, String laneId) {

        this.passageId = validateId(passageId, "Passage ID");
        this.tagId = validateId(tagId, "Tag ID");
        this.plazaId = validateId(plazaId, "Plaza ID");
        this.laneId = validateId(laneId, "Lane ID");
    }

    private String validateId(String id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(fieldName + " cannot be empty");
        }

        id = id.trim().toUpperCase(Locale.ROOT);

        if (!id.matches("[A-Z0-9-]{1,40}")) {
            throw new IllegalArgumentException(
                    fieldName + " must contain 1-40 letters, digits or hyphens"
            );
        }

        return id;
    }

    public String getPassageId() {
        return passageId;
    }

    public String getTagId() {
        return tagId;
    }

    public String getPlazaId() {
        return plazaId;
    }

    public String getLaneId() {
        return laneId;
    }
}
