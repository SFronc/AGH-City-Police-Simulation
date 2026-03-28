package Configuration;

public class CountryAdminLevels {
    final private String code;
    final private String label;
    final private int cityAdminLevel;
    final private int districtAdminLevel;
    final private int relationId;
    final private String isoCode;

    CountryAdminLevels(String code, String label, int cityAdminLevel, int districtAdminLevel, String isoCode, int relationId){
        System.out.println("creating country admin levels");
        System.out.println(code);
        System.out.println(label);
        System.out.println(cityAdminLevel);
        System.out.println(districtAdminLevel);
        System.out.println("------------------");

        this.code = code;
        this.label = label;
        this.cityAdminLevel = cityAdminLevel;
        this.districtAdminLevel = districtAdminLevel;
        this.isoCode = isoCode;
        this.relationId = relationId;
    }

    public String getCode(){return code;}
    public String getLabel(){return label;}
    public String getIsoCode(){return isoCode;}
    public int getRelationId(){return relationId;}
    public int getCityAdminLevel(){return cityAdminLevel;}
    public int getDistrictAdminLevel(){return districtAdminLevel;}

    public String toString() {
        return label;  // this makes JComboBox show the label
    }

}



