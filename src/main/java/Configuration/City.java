package Configuration;

public class City {
    final private String name;
    final private String countryName;
    final private int adminLevel;
    final private int districtAdminLevel;

    City(String name, String countryName, int adminLevel, int districtAdminLevel){
        System.out.println("creating country admin levels");
        System.out.println(name);
        System.out.println(countryName);
        System.out.println(adminLevel);
        System.out.println(districtAdminLevel);
        System.out.println("------------------");

        this.name = name;
        this.countryName = countryName;
        this.adminLevel = adminLevel;
        this.districtAdminLevel = districtAdminLevel;
    }

    public String getName(){return name;}
    public String getCountryName(){return countryName;}
    public int getAdminLevel(){return adminLevel;}
    public int getDistrictAdminLevel(){return districtAdminLevel;}

    public String toString() {
        return name + ", " + countryName;  // this makes JComboBox show the label
    }

}



