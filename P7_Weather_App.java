// #7
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public class P7_Weather_App {
    record ForecastDay(String day, double highC, double lowC, String condition, int precipitationChance, int humidity) {
    }

    record CityWeather(String city, String country, double temperatureC, double feelsLikeC, int humidity,
                       int pressureHpa, double windKmh, String windDirection, double visibilityKm,
                       String condition, String sunrise, String sunset, List<ForecastDay> forecast) {
    }

    interface WeatherService {
        List<CityWeather> allCities();

        Optional<CityWeather> currentFor(String cityName);

        String sourceLabel();
    }

    static final class SampleWeatherService implements WeatherService {
        private final List<CityWeather> cities = buildDataset();

        @Override
        public List<CityWeather> allCities() {
            return cities;
        }

        @Override
        public Optional<CityWeather> currentFor(String cityName) {
            return cities.stream().filter(c -> c.city().equalsIgnoreCase(cityName.trim())).findFirst();
        }

        @Override
        public String sourceLabel() {
            return "built-in sample data (not live)";
        }

        private static ForecastDay day(String name, double high, double low, String condition, int precip, int humidity) {
            return new ForecastDay(name, high, low, condition, precip, humidity);
        }

        private static List<CityWeather> buildDataset() {
            List<CityWeather> list = new ArrayList<>();
            list.add(new CityWeather("Mumbai", "India", 32.0, 36.0, 78, 1008, 44.0, "SW", 6.0, "Hazy", "06:12", "18:08",
                    List.of(day("Today", 33, 27, "Hazy", 20, 78), day("Tomorrow", 32, 27, "Rain showers", 80, 84),
                            day("Day 3", 31, 26, "Rain showers", 75, 86), day("Day 4", 32, 27, "Cloudy", 40, 80),
                            day("Day 5", 33, 27, "Partly cloudy", 30, 76))));
            list.add(new CityWeather("Delhi", "India", 30.0, 33.0, 45, 1010, 12.0, "NW", 8.0, "Clear", "06:05", "17:58",
                    List.of(day("Today", 31, 19, "Clear", 0, 45), day("Tomorrow", 32, 20, "Sunny", 0, 42),
                            day("Day 3", 30, 19, "Partly cloudy", 10, 48), day("Day 4", 29, 18, "Cloudy", 20, 52),
                            day("Day 5", 30, 19, "Clear", 5, 46))));
            list.add(new CityWeather("Bengaluru", "India", 27.0, 28.0, 62, 1014, 14.0, "E", 10.0, "Partly cloudy", "06:08", "18:02",
                    List.of(day("Today", 28, 20, "Partly cloudy", 20, 62), day("Tomorrow", 28, 20, "Cloudy", 30, 65),
                            day("Day 3", 27, 20, "Light rain", 60, 72), day("Day 4", 28, 21, "Partly cloudy", 25, 63),
                            day("Day 5", 29, 21, "Sunny", 10, 58))));
            list.add(new CityWeather("Chennai", "India", 34.0, 38.0, 74, 1009, 20.0, "SE", 7.0, "Humid and cloudy", "05:58", "17:52",
                    List.of(day("Today", 35, 28, "Humid and cloudy", 30, 74), day("Tomorrow", 34, 28, "Rain showers", 70, 80),
                            day("Day 3", 33, 27, "Rain showers", 65, 82), day("Day 4", 34, 28, "Cloudy", 40, 76),
                            day("Day 5", 35, 28, "Partly cloudy", 25, 73))));
            list.add(new CityWeather("Kolkata", "India", 31.0, 35.0, 70, 1007, 16.0, "S", 6.0, "Cloudy", "05:52", "17:28",
                    List.of(day("Today", 32, 26, "Cloudy", 35, 70), day("Tomorrow", 31, 26, "Rain showers", 72, 79),
                            day("Day 3", 30, 25, "Rain showers", 68, 81), day("Day 4", 31, 26, "Cloudy", 40, 74),
                            day("Day 5", 32, 26, "Partly cloudy", 30, 71))));
            list.add(new CityWeather("London", "United Kingdom", 14.0, 12.0, 71, 1018, 24.0, "W", 9.0, "Overcast", "06:48", "17:12",
                    List.of(day("Today", 15, 9, "Overcast", 40, 71), day("Tomorrow", 14, 8, "Light rain", 65, 76),
                            day("Day 3", 13, 7, "Rain", 78, 80), day("Day 4", 15, 9, "Cloudy", 35, 70),
                            day("Day 5", 16, 10, "Partly cloudy", 20, 66))));
            list.add(new CityWeather("New York", "United States", 18.0, 18.0, 55, 1020, 18.0, "NE", 12.0, "Clear", "06:22", "17:44",
                    List.of(day("Today", 19, 11, "Clear", 5, 55), day("Tomorrow", 20, 12, "Sunny", 0, 50),
                            day("Day 3", 18, 11, "Partly cloudy", 15, 57), day("Day 4", 17, 10, "Cloudy", 30, 61),
                            day("Day 5", 19, 12, "Clear", 10, 54))));
            list.add(new CityWeather("Tokyo", "Japan", 22.0, 23.0, 66, 1015, 15.0, "S", 11.0, "Partly cloudy", "05:36", "17:08",
                    List.of(day("Today", 23, 17, "Partly cloudy", 20, 66), day("Tomorrow", 22, 16, "Cloudy", 35, 70),
                            day("Day 3", 21, 16, "Light rain", 62, 75), day("Day 4", 23, 17, "Partly cloudy", 25, 67),
                            day("Day 5", 24, 18, "Sunny", 10, 60))));
            list.add(new CityWeather("Sydney", "Australia", 25.0, 26.0, 58, 1022, 26.0, "NE", 14.0, "Sunny", "05:42", "19:18",
                    List.of(day("Today", 26, 18, "Sunny", 5, 58), day("Tomorrow", 27, 19, "Sunny", 0, 54),
                            day("Day 3", 25, 18, "Partly cloudy", 15, 60), day("Day 4", 24, 17, "Cloudy", 30, 64),
                            day("Day 5", 26, 18, "Sunny", 10, 57))));
            list.add(new CityWeather("Dubai", "United Arab Emirates", 41.0, 44.0, 28, 1005, 22.0, "NW", 9.0, "Sunny and hot", "06:18", "17:42",
                    List.of(day("Today", 42, 31, "Sunny and hot", 0, 28), day("Tomorrow", 41, 31, "Sunny", 0, 30),
                            day("Day 3", 40, 30, "Sunny", 0, 32), day("Day 4", 41, 31, "Sunny and hot", 0, 29),
                            day("Day 5", 42, 32, "Sunny and hot", 0, 27))));
            return List.copyOf(list);
        }
    }

    static final class OpenWeatherMapService implements WeatherService {
        private final SampleWeatherService fallback = new SampleWeatherService();
        private final String apiKey;
        private boolean fallbackNoticeShown;

        OpenWeatherMapService(String apiKey) {
            this.apiKey = apiKey;
        }

        @Override
        public List<CityWeather> allCities() {
            return fallback.allCities();
        }

        @Override
        public String sourceLabel() {
            return "OpenWeatherMap live API when reachable, otherwise built-in sample data";
        }

        @Override
        public Optional<CityWeather> currentFor(String cityName) {
            try {
                String query = URLEncoder.encode(cityName.trim(), StandardCharsets.UTF_8);
                String url = "https:" + "//api.openweathermap.org/data/2.5/weather?q=" + query
                        + "&units=metric&appid=" + apiKey;
                HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
                HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode());
                }
                CityWeather live = parseOpenWeatherJson(response.body());
                Optional<CityWeather> sample = fallback.currentFor(live.city());
                if (sample.isPresent()) {
                    CityWeather s = sample.get();
                    live = new CityWeather(live.city(), s.country(), live.temperatureC(), live.feelsLikeC(), live.humidity(),
                            live.pressureHpa(), live.windKmh(), live.windDirection(), live.visibilityKm(),
                            live.condition(), live.sunrise(), live.sunset(), s.forecast());
                }
                System.out.println("Live data received from OpenWeatherMap for " + live.city() + ".");
                return Optional.of(live);
            } catch (IOException | InterruptedException | RuntimeException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                if (!fallbackNoticeShown) {
                    System.out.println("Live fetch failed (" + e.getMessage() + "). Falling back to built-in sample data, which is not live.");
                    fallbackNoticeShown = true;
                }
                return fallback.currentFor(cityName);
            }
        }
    }

    static CityWeather parseOpenWeatherJson(String json) {
        String city = extractString(json, "\"name\"");
        double temp = extractNumber(json, "\"temp\"");
        double feels = extractNumber(json, "\"feels_like\"");
        int humidity = (int) Math.round(extractNumber(json, "\"humidity\""));
        int pressure = (int) Math.round(extractNumber(json, "\"pressure\""));
        double windMs = extractNumber(json, "\"speed\"");
        double windDeg = extractNumber(json, "\"deg\"");
        double visibilityM = extractNumber(json, "\"visibility\"");
        String description = extractString(json, "\"description\"");
        long sunrise = (long) extractNumber(json, "\"sunrise\"");
        long sunset = (long) extractNumber(json, "\"sunset\"");
        String country = extractString(json, "\"country\"");
        return new CityWeather(city, country, temp, feels, humidity, pressure, windMs * 3.6,
                compassDirection(windDeg), visibilityM / 1000.0, capitalize(description),
                formatEpoch(sunrise), formatEpoch(sunset), List.of());
    }

    static double extractNumber(String json, String key) {
        int start = json.indexOf(key);
        if (start < 0) {
            throw new IllegalArgumentException("Missing field " + key);
        }
        int colon = json.indexOf(':', start + key.length());
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        int j = i;
        while (j < json.length() && "-+0123456789.eE".indexOf(json.charAt(j)) >= 0) {
            j++;
        }
        return Double.parseDouble(json.substring(i, j));
    }

    static String extractString(String json, String key) {
        int start = json.indexOf(key);
        if (start < 0) {
            throw new IllegalArgumentException("Missing field " + key);
        }
        int colon = json.indexOf(':', start + key.length());
        int firstQuote = json.indexOf('"', colon);
        int secondQuote = json.indexOf('"', firstQuote + 1);
        return json.substring(firstQuote + 1, secondQuote);
    }

    static String compassDirection(double degrees) {
        String[] points = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int index = (int) Math.round(((degrees % 360) + 360) % 360 / 45.0) % 8;
        return points[index];
    }

    static String formatEpoch(long epochSeconds) {
        return DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC).format(Instant.ofEpochSecond(epochSeconds));
    }

    static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    static double celsiusToFahrenheit(double celsius) {
        return celsius * 9.0 / 5.0 + 32.0;
    }

    static double kmhToMph(double kmh) {
        return kmh * 0.621371;
    }

    private final WeatherService service;
    private final BufferedReader reader;
    private final Set<String> favorites = new LinkedHashSet<>();
    private boolean imperial;

    P7_Weather_App(WeatherService service, BufferedReader reader) {
        this.service = service;
        this.reader = reader;
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("selftest")) {
            runSelfTest();
            return;
        }
        String apiKey = System.getenv("OPENWEATHER_API_KEY");
        WeatherService service = (apiKey == null || apiKey.isBlank())
                ? new SampleWeatherService()
                : new OpenWeatherMapService(apiKey.trim());
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new P7_Weather_App(service, reader).run();
    }

    static void runSelfTest() {
        String payload = "{\"coord\":{\"lon\":72.87,\"lat\":19.07},"
                + "\"weather\":[{\"id\":721,\"main\":\"Haze\",\"description\":\"haze\",\"icon\":\"50d\"}],"
                + "\"main\":{\"temp\":32.5,\"feels_like\":36.2,\"temp_min\":31.0,\"temp_max\":33.0,\"pressure\":1008,\"humidity\":78},"
                + "\"visibility\":6000,\"wind\":{\"speed\":5.0,\"deg\":225},"
                + "\"sys\":{\"country\":\"IN\",\"sunrise\":1734392520,\"sunset\":1734435480},\"name\":\"Mumbai\"}";
        CityWeather parsed = parseOpenWeatherJson(payload);
        check(parsed.city().equals("Mumbai"), "parser city");
        check(Math.abs(parsed.temperatureC() - 32.5) < 0.001, "parser temperature");
        check(Math.abs(parsed.feelsLikeC() - 36.2) < 0.001, "parser feels like");
        check(parsed.humidity() == 78, "parser humidity");
        check(parsed.pressureHpa() == 1008, "parser pressure");
        check(Math.abs(parsed.windKmh() - 18.0) < 0.001, "parser wind km/h");
        check(parsed.windDirection().equals("SW"), "parser wind direction");
        check(Math.abs(parsed.visibilityKm() - 6.0) < 0.001, "parser visibility");
        check(parsed.condition().equals("Haze"), "parser condition");
        check(Math.abs(celsiusToFahrenheit(30.0) - 86.0) < 0.001, "30C equals 86F");
        check(Math.abs(celsiusToFahrenheit(0.0) - 32.0) < 0.001, "0C equals 32F");
        check(Math.abs(kmhToMph(100.0) - 62.1371) < 0.001, "100 km/h equals 62.1371 mph");
        SampleWeatherService sample = new SampleWeatherService();
        check(sample.allCities().size() == 10, "dataset has 10 cities");
        check(sample.allCities().stream().allMatch(c -> c.forecast().size() == 5), "every city has 5 forecast days");
        System.out.println("Self-test passed: JSON parser, unit conversions, and dataset checks.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new IllegalStateException("Self-test failed: " + label);
        }
        System.out.println("PASS " + label);
    }

    void run() {
        System.out.println("=== P7 Weather App ===");
        System.out.println("Data source: " + service.sourceLabel() + ".");
        if (service instanceof SampleWeatherService) {
            System.out.println("Set OPENWEATHER_API_KEY to enable live OpenWeatherMap fetching.");
        }
        while (true) {
            printMenu();
            String choice = readLine("Enter choice: ");
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> showCurrent();
                case "2" -> showForecast();
                case "3" -> listCities();
                case "4" -> toggleUnits();
                case "5" -> compareCities();
                case "6" -> addFavorite();
                case "7" -> listFavorites();
                case "8" -> showAlerts();
                case "9" -> showStatistics();
                case "0" -> {
                    System.out.println("Goodbye.");
                    return;
                }
                default -> System.out.println("Invalid choice. Enter a number from 0 to 9.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. Current weather by city");
        System.out.println("2. 5-day forecast by city");
        System.out.println("3. List available cities");
        System.out.println("4. Toggle units (current: " + (imperial ? "Fahrenheit, mph" : "Celsius, km/h") + ")");
        System.out.println("5. Compare two cities");
        System.out.println("6. Add favorite city");
        System.out.println("7. List favorite cities");
        System.out.println("8. Weather alerts");
        System.out.println("9. Dataset statistics");
        System.out.println("0. Exit");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                System.out.println();
                System.out.println("Input closed. Exiting.");
                return null;
            }
            return line;
        } catch (IOException e) {
            System.out.println("Input error. Exiting.");
            return null;
        }
    }

    private Optional<CityWeather> promptForCity(String prompt) {
        String input = readLine(prompt);
        if (input == null) {
            return Optional.empty();
        }
        String query = input.trim();
        if (query.isEmpty()) {
            System.out.println("City name cannot be empty.");
            return Optional.empty();
        }
        Optional<CityWeather> exact = service.currentFor(query);
        if (exact.isPresent()) {
            return exact;
        }
        List<CityWeather> matches = service.allCities().stream()
                .filter(c -> c.city().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .toList();
        if (matches.isEmpty()) {
            System.out.println("No city found matching \"" + query + "\". Use option 3 to list available cities.");
            return Optional.empty();
        }
        if (matches.size() == 1) {
            return Optional.of(matches.get(0));
        }
        System.out.println("Multiple matches for \"" + query + "\":");
        for (int i = 0; i < matches.size(); i++) {
            System.out.println((i + 1) + ". " + matches.get(i).city() + ", " + matches.get(i).country());
        }
        String pick = readLine("Enter number to select, or 0 to cancel: ");
        if (pick == null) {
            return Optional.empty();
        }
        try {
            int index = Integer.parseInt(pick.trim());
            if (index >= 1 && index <= matches.size()) {
                return Optional.of(matches.get(index - 1));
            }
            System.out.println("Selection cancelled.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid selection.");
        }
        return Optional.empty();
    }

    private String formatTemp(double celsius) {
        if (imperial) {
            return String.format(Locale.ROOT, "%.1f F", celsiusToFahrenheit(celsius));
        }
        return String.format(Locale.ROOT, "%.1f C", celsius);
    }

    private String formatWind(double kmh) {
        if (imperial) {
            return String.format(Locale.ROOT, "%.1f mph", kmhToMph(kmh));
        }
        return String.format(Locale.ROOT, "%.1f km/h", kmh);
    }

    private void showCurrent() {
        Optional<CityWeather> found = promptForCity("Enter city name: ");
        found.ifPresent(this::printCurrent);
    }

    private void printCurrent(CityWeather c) {
        System.out.println();
        System.out.println("--- " + c.city() + ", " + c.country() + " ---");
        System.out.println("Condition: " + c.condition());
        System.out.println("Temperature: " + formatTemp(c.temperatureC()) + " (feels like " + formatTemp(c.feelsLikeC()) + ")");
        System.out.println("Humidity: " + c.humidity() + "%");
        System.out.println("Pressure: " + c.pressureHpa() + " hPa");
        System.out.println("Wind: " + formatWind(c.windKmh()) + " from " + c.windDirection());
        System.out.println("Visibility: " + String.format(Locale.ROOT, "%.1f km", c.visibilityKm()));
        System.out.println("Sunrise: " + c.sunrise() + "  Sunset: " + c.sunset());
        printAlertsFor(c);
    }

    private void showForecast() {
        Optional<CityWeather> found = promptForCity("Enter city name: ");
        if (found.isEmpty()) {
            return;
        }
        CityWeather c = found.get();
        System.out.println();
        System.out.println("--- 5-day forecast for " + c.city() + ", " + c.country() + " ---");
        if (c.forecast().isEmpty()) {
            System.out.println("No forecast available for this city.");
            return;
        }
        System.out.printf(Locale.ROOT, "%-10s %-22s %10s %10s %10s %10s%n", "Day", "Condition", "High", "Low", "Rain %", "Humidity");
        for (ForecastDay d : c.forecast()) {
            System.out.printf(Locale.ROOT, "%-10s %-22s %10s %10s %9d%% %9d%%%n",
                    d.day(), d.condition(), formatTemp(d.highC()), formatTemp(d.lowC()),
                    d.precipitationChance(), d.humidity());
        }
    }

    private void listCities() {
        System.out.println();
        System.out.println("Available cities (" + service.allCities().size() + "):");
        for (CityWeather c : service.allCities()) {
            System.out.println("- " + c.city() + ", " + c.country() + ": " + formatTemp(c.temperatureC()) + ", " + c.condition());
        }
    }

    private void toggleUnits() {
        imperial = !imperial;
        System.out.println("Units switched to " + (imperial ? "Fahrenheit and mph." : "Celsius and km/h."));
    }

    private void compareCities() {
        Optional<CityWeather> first = promptForCity("Enter first city: ");
        if (first.isEmpty()) {
            return;
        }
        Optional<CityWeather> second = promptForCity("Enter second city: ");
        if (second.isEmpty()) {
            return;
        }
        CityWeather a = first.get();
        CityWeather b = second.get();
        System.out.println();
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "", a.city(), b.city());
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "Condition", a.condition(), b.condition());
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "Temperature", formatTemp(a.temperatureC()), formatTemp(b.temperatureC()));
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "Feels like", formatTemp(a.feelsLikeC()), formatTemp(b.feelsLikeC()));
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "Humidity", a.humidity() + "%", b.humidity() + "%");
        System.out.printf(Locale.ROOT, "%-22s %-24s %-24s%n", "Wind", formatWind(a.windKmh()) + " " + a.windDirection(),
                formatWind(b.windKmh()) + " " + b.windDirection());
        double diff = Math.abs(a.temperatureC() - b.temperatureC());
        String warmer = a.temperatureC() == b.temperatureC() ? "Both cities are equally warm."
                : (a.temperatureC() > b.temperatureC() ? a.city() : b.city()) + " is warmer by "
                + (imperial ? String.format(Locale.ROOT, "%.1f F", diff * 9.0 / 5.0)
                        : String.format(Locale.ROOT, "%.1f C", diff)) + ".";
        System.out.println(warmer);
    }

    private void addFavorite() {
        Optional<CityWeather> found = promptForCity("Enter city to add to favorites: ");
        if (found.isEmpty()) {
            return;
        }
        String city = found.get().city();
        if (favorites.add(city)) {
            System.out.println(city + " added to favorites.");
        } else {
            System.out.println(city + " is already in favorites.");
        }
    }

    private void listFavorites() {
        System.out.println();
        if (favorites.isEmpty()) {
            System.out.println("No favorite cities yet. Use option 6 to add one.");
            return;
        }
        System.out.println("Favorite cities:");
        for (String city : favorites) {
            service.currentFor(city).ifPresent(c -> System.out.println(
                    "- " + c.city() + ", " + c.country() + ": " + formatTemp(c.temperatureC()) + ", " + c.condition()));
        }
    }

    private List<String> alertsFor(CityWeather c) {
        List<String> alerts = new ArrayList<>();
        if (c.temperatureC() >= 40.0) {
            alerts.add("Heat alert: " + c.city() + " is at " + formatTemp(c.temperatureC()) + ". Stay hydrated and avoid midday sun.");
        }
        if (c.windKmh() >= 40.0) {
            alerts.add("Wind alert: " + c.city() + " wind is " + formatWind(c.windKmh()) + " from " + c.windDirection() + ".");
        }
        for (ForecastDay d : c.forecast()) {
            if (d.precipitationChance() >= 70) {
                alerts.add("Rain alert: " + c.city() + " has " + d.precipitationChance() + "% rain chance " + d.day().toLowerCase(Locale.ROOT) + " (" + d.condition() + ").");
            }
            if (d.highC() >= 40.0) {
                alerts.add("Heat alert: " + c.city() + " forecast high of " + formatTemp(d.highC()) + " " + d.day().toLowerCase(Locale.ROOT) + ".");
            }
        }
        return alerts;
    }

    private void printAlertsFor(CityWeather c) {
        List<String> alerts = alertsFor(c);
        if (!alerts.isEmpty()) {
            System.out.println("Alerts:");
            alerts.forEach(a -> System.out.println("- " + a));
        }
    }

    private void showAlerts() {
        System.out.println();
        System.out.println("Weather alerts across all cities:");
        boolean any = false;
        for (CityWeather c : service.allCities()) {
            for (String alert : alertsFor(c)) {
                System.out.println("- " + alert);
                any = true;
            }
        }
        if (!any) {
            System.out.println("No active alerts.");
        }
    }

    private void showStatistics() {
        List<CityWeather> cities = service.allCities();
        CityWeather hottest = cities.stream().max(Comparator.comparingDouble(CityWeather::temperatureC)).orElseThrow();
        CityWeather coldest = cities.stream().min(Comparator.comparingDouble(CityWeather::temperatureC)).orElseThrow();
        CityWeather mostHumid = cities.stream().max(Comparator.comparingInt(CityWeather::humidity)).orElseThrow();
        double average = cities.stream().mapToDouble(CityWeather::temperatureC).average().orElse(0.0);
        System.out.println();
        System.out.println("Dataset statistics (" + cities.size() + " cities, " + service.sourceLabel() + "):");
        System.out.println("Hottest: " + hottest.city() + " at " + formatTemp(hottest.temperatureC()));
        System.out.println("Coldest: " + coldest.city() + " at " + formatTemp(coldest.temperatureC()));
        System.out.println("Most humid: " + mostHumid.city() + " at " + mostHumid.humidity() + "%");
        System.out.println("Average temperature: " + formatTemp(average));
    }
}
