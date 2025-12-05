package model;

import java.time.LocalDateTime;

public class StopSearchRecord {

    private String type;
    private LocalDateTime dateTime;

    private Boolean partOfPolicingOperation;
    private String policingOperation;

    private Double latitude;
    private Double longitude;

    private String gender;
    private String ageRange;

    private String selfDefinedEthnicity;
    private String officerDefinedEthnicity;

    private String legislation;
    private String objectOfSearch;

    private String outcome;
    private Boolean outcomeLinkedToObject;

    private Boolean removalOfMoreThanOuterClothing;

    private String policeForce;
    private String rawDateTimeString;

    public StopSearchRecord(
            String type,
            LocalDateTime dateTime,
            Boolean partOfPolicingOperation,
            String policingOperation,
            Double latitude,
            Double longitude,
            String gender,
            String ageRange,
            String selfDefinedEthnicity,
            String officerDefinedEthnicity,
            String legislation,
            String objectOfSearch,
            String outcome,
            Boolean outcomeLinkedToObject,
            Boolean removalOfMoreThanOuterClothing,
            String policeForce,
            String rawDateTimeString) {

        this.type = type;
        this.dateTime = dateTime;
        this.partOfPolicingOperation = partOfPolicingOperation;
        this.policingOperation = policingOperation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.gender = gender;
        this.ageRange = ageRange;
        this.selfDefinedEthnicity = selfDefinedEthnicity;
        this.officerDefinedEthnicity = officerDefinedEthnicity;
        this.legislation = legislation;
        this.objectOfSearch = objectOfSearch;
        this.outcome = outcome;
        this.outcomeLinkedToObject = outcomeLinkedToObject;
        this.removalOfMoreThanOuterClothing = removalOfMoreThanOuterClothing;
        this.policeForce = policeForce;
        this.rawDateTimeString = rawDateTimeString;
    }

    public String getType() { return type; }
    public LocalDateTime getDateTime() { return dateTime; }
    public Boolean getPartOfPolicingOperation() { return partOfPolicingOperation; }
    public String getPolicingOperation() { return policingOperation; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getGender() { return gender; }
    public String getAgeRange() { return ageRange; }
    public String getSelfDefinedEthnicity() { return selfDefinedEthnicity; }
    public String getOfficerDefinedEthnicity() { return officerDefinedEthnicity; }
    public String getLegislation() { return legislation; }
    public String getObjectOfSearch() { return objectOfSearch; }
    public String getOutcome() { return outcome; }
    public Boolean getOutcomeLinkedToObject() { return outcomeLinkedToObject; }
    public Boolean getRemovalOfMoreThanOuterClothing() { return removalOfMoreThanOuterClothing; }
    public String getPoliceForce() { return policeForce; }
    public String getRawDateTimeString() { return rawDateTimeString; }

    @Override
    public String toString() {
        return "StopSearchRecord{" +
                "type='" + type + '\'' +
                ", dateTime=" + dateTime +
                ", gender='" + gender + '\'' +
                ", ageRange='" + ageRange + '\'' +
                ", selfDefinedEthnicity='" + selfDefinedEthnicity + '\'' +
                ", officerDefinedEthnicity='" + officerDefinedEthnicity + '\'' +
                ", legislation='" + legislation + '\'' +
                ", objectOfSearch='" + objectOfSearch + '\'' +
                ", outcome='" + outcome + '\'' +
                ", policeForce='" + policeForce + '\'' +
                '}';
    }
}
