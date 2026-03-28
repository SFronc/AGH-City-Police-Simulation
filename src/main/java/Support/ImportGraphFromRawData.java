package Support;

import Configuration.City;
import Configuration.CountryAdminLevels;
import Visualisation.Map;
import de.westnordost.osmapi.map.MapDataParser;
import de.westnordost.osmapi.map.OsmMapDataFactory;
import de.westnordost.osmapi.map.data.BoundingBox;
import org.apache.commons.io.FileUtils;
import utils.Logger;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class ImportGraphFromRawData {

    private static final String RAW_DATA_FILE_1 = "export";
    private static final String RAW_DATA_FILE_2 = "Raw.osm";
    private static final String RAW_DATA_DISTRICT_FILE_1 = "export";
    private static final String RAW_DATA_DISTRICT_FILE_2 = "DistrictsRaw.osm";
    private static final String RAW_DATA_PATH = "OsmRawData/";
    private static final String QUERY_1 = "area[\"admin_level\"=\"";
    private static final String QUERY_2 = "\"][name=\"";
    private static final String QUERY_3 = "\"]->.a;(way(area.a)[\"highway\"~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|motorway_link|trunk_link|primary_link|secondary_link|tertiary_link|living_street|service|pedestrian|track|road)$\"][\"crossing\"!~\".\"][\"name\"];);out meta;>;out meta qt;";
    private static final String API_URL = "https://overpass-api.de/api/interpreter";
    private static final String QUERY_DISTRICT_1 = "area[\"admin_level\"=";
    private static final String QUERY_DISTRICT_2 = "][name=\"";
    private static final String QUERY_DISTRICT_3 = "\"]->.a;(relation(area.a)[\"admin_level\"=";
    private static final String QUERY_DISTRICT_4 = "][boundary=administrative][\"name\"];);out meta;>;out meta qt;";
    private static final int TIME_BETWEEN_REQUESTS = 5000; // milliseconds

    private ImportGraphFromRawData() {
    }

    public static Map createMap(City city) throws IOException {
        String cityName = city.getName();
        int cityAdminLevel = city.getAdminLevel();
        int districtAdminLevel = city.getDistrictAdminLevel();

        System.out.println("city name: " + cityName);
        System.out.println("city admin level: " + cityAdminLevel);
        System.out.println("district admin level: " + districtAdminLevel);


//        ParsingMapDataHandler dataHandler = handleRawData(RAW_DATA_PATH + RAW_DATA_FILE_1 + cityName + RAW_DATA_FILE_2, QUERY_1 + cityAdminLevel + QUERY_2 + cityName + QUERY_3, cityName, false, false);

        boolean triedToFetchCityFromFile = false;
        int[] cityLevelCandidates = {cityAdminLevel, cityAdminLevel - 1, cityAdminLevel + 1,  cityAdminLevel - 2, cityAdminLevel + 2, cityAdminLevel - 3, cityAdminLevel + 3};
        ParsingMapDataHandler dataHandler = null;
        System.out.println("Processing city: " + cityName);
        int iteratorCounter = 0;
        for (int cityLevel : cityLevelCandidates) {
            System.out.println("checking " + cityLevel);

            if(cityLevel <= 2){
                continue;
            }

            String query = QUERY_1 + cityLevel + QUERY_2 + cityName + QUERY_3;
            String filePath = RAW_DATA_PATH + RAW_DATA_FILE_1 + cityName + RAW_DATA_FILE_2;

            try {
                int sleepDuration = TIME_BETWEEN_REQUESTS * iteratorCounter;
                Thread.sleep(sleepDuration);
                iteratorCounter++;
                dataHandler = handleRawData(filePath, query, cityName, false, triedToFetchCityFromFile);
                triedToFetchCityFromFile = true;

                // Simple success check: do we have any ways/nodes?
                if (!dataHandler.isEmpty()) {
                    System.out.println("City boundary found with admin_level=" + cityLevel);
                    cityAdminLevel = cityLevel;
                    break;
                }
            } catch (Exception e) {
                System.out.println("City query failed at admin_level=" + cityLevel + ": " + e.getMessage());
            }
        }


        ParsingMapDataHandler districtDataHandler = null;
        List<Integer> list = new ArrayList<>();
        list.add(districtAdminLevel);
        for (int v = 1; v <= 3; v++) {
            int up   = districtAdminLevel + v;
            int down = districtAdminLevel - v;

            if (up   > cityAdminLevel) list.add(up);
            if (down > cityAdminLevel) list.add(down);
        }
        list.add(cityAdminLevel);
        int[] candidateLevels = list.stream().mapToInt(i -> i).toArray();


        boolean triedToFetchDataFromFile = false;


        for (int level : candidateLevels) {
            String districtQuery = QUERY_DISTRICT_1 + cityAdminLevel +
                    QUERY_DISTRICT_2 + cityName +
                    QUERY_DISTRICT_3 + level +
                    QUERY_DISTRICT_4;

            String filePath = RAW_DATA_PATH + RAW_DATA_DISTRICT_FILE_1 + cityName + RAW_DATA_DISTRICT_FILE_2;



            try {
                int sleepDuration = TIME_BETWEEN_REQUESTS * iteratorCounter;
                System.out.println("checking districts at admin_level=" + level);
                Thread.sleep(sleepDuration);
                System.out.println("waited" + sleepDuration + "ms");


                iteratorCounter++;
                districtDataHandler = handleRawData(filePath, districtQuery, cityName, true, triedToFetchDataFromFile);
                triedToFetchDataFromFile = true;

                if (districtDataHandler.getDistricts() != null && !districtDataHandler.getDistricts().isEmpty()) {
                    System.out.println("Districts loaded successfully using admin_level=" + level);
                    break;
                } else {
                    System.out.println("No districts at admin_level=" + level + ", trying next...");
                }
            } catch (Exception e) {
                System.out.println("Failed at admin_level=" + level + ": " + e.getMessage());
            }
        }

        Logger.getInstance().logNewOtherMessage("Loaded map data.");

        BoundingBox boundingBox = new BoundingBox(dataHandler.getMinLatitude(), dataHandler.getMinLongitude(), dataHandler.getMaxLatitude(), dataHandler.getMaxLongitude());
        return new Map(dataHandler.getGraph(), dataHandler.getNodesMap(), boundingBox, districtDataHandler.getDistricts());
    }

    public static ParsingMapDataHandler handleRawData(String rawDataFilePath, String query, String cityName, boolean districtData, boolean getDataFromRequest) throws IOException {
        ParsingMapDataHandler dataHandler;

        if(getDataFromRequest){
            System.out.println("couln't find file at: " + rawDataFilePath);
            dataHandler = handleRawDataFromRequest(query, cityName, districtData);
        } else{
            try {
                InputStream fin = new FileInputStream(rawDataFilePath);
                dataHandler = handleInputStream(cityName, fin, true, districtData);
                // close the file:
                fin.close();
            } catch (IOException e) {
                System.out.println("couln't find file at: " + rawDataFilePath);
                dataHandler = handleRawDataFromRequest(query, cityName, districtData);
            }
        }

        return dataHandler;
    }

    public static ParsingMapDataHandler handleRawDataFromRequest(String query, String cityName, boolean districtData) throws IOException {

        HttpURLConnection urlConn = makeRequest(API_URL, query);
        InputStream inputStream = urlConn.getInputStream();
        return handleInputStream(cityName, inputStream, false, districtData);
    }

    public static ParsingMapDataHandler handleInputStream(String cityName, InputStream inputStream, boolean doesFileExist, boolean districtData) throws IOException {
        BufferedInputStream bin;

        if (!doesFileExist) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            inputStream.transferTo(baos);
            InputStream firstClone = new ByteArrayInputStream(baos.toByteArray());
            InputStream secondClone = new ByteArrayInputStream(baos.toByteArray());

            writeRawDataToFile(cityName, firstClone, districtData);

            bin = new BufferedInputStream(secondClone);
        } else {
            bin = new BufferedInputStream(inputStream);
        }

        ParsingMapDataHandler dataHandler = new ParsingMapDataHandler();
        OsmMapDataFactory factory = new OsmMapDataFactory();
        MapDataParser mapDataParser = new MapDataParser(dataHandler, factory);
        mapDataParser.parse(bin);
        return dataHandler;
    }

    public static void writeRawDataToFile(String cityName, InputStream inputStream, boolean districtData) throws IOException {
        File myObj;
        if (districtData) {
            myObj = new File(RAW_DATA_PATH + RAW_DATA_DISTRICT_FILE_1 + cityName + RAW_DATA_DISTRICT_FILE_2);
        } else {
            myObj = new File(RAW_DATA_PATH + RAW_DATA_FILE_1 + cityName + RAW_DATA_FILE_2);
        }
        FileUtils.copyInputStreamToFile(inputStream, myObj);
    }

    public static HttpURLConnection makeRequest(String apiURL, String query) throws IOException {
        URL url = new URL(apiURL);
        HttpURLConnection urlConn = (HttpURLConnection) url.openConnection();
        urlConn.setRequestMethod("POST");
        urlConn.setDoOutput(true);
        urlConn.setRequestProperty("data", query);
        urlConn.setRequestProperty("Content-Length", Integer.toString(query.length()));
        urlConn.getOutputStream().write(query.getBytes(StandardCharsets.UTF_8));
        return urlConn;
    }
}