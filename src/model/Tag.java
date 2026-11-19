package model;

public class Tag {
    private String tagId;
    private String registrationNumber;
    private String walletId;
    private TagStatus status;

    public Tag(String tagId, String registrationNumber, String walletId) {

        this.tagId = tagId;
        this.registrationNumber = registrationNumber;
        this.walletId = walletId;
        this.status = TagStatus.ACTIVE;
    }

    public String getTagId() {
        return tagId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getWalletId() {
        return walletId;
    }

    public TagStatus getStatus() {
        return status;
    }

    public void setStatus(TagStatus status) {
        this.status = status;
    }
}
