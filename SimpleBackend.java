import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SimpleBackend {

    static class Location {
        int id;
        String name;
        String category; 
        int capacity;
        int currentCount;

        public Location(int id, String name, String category, int capacity) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.capacity = capacity;
            Random rand = new Random();
            this.currentCount = rand.nextInt(capacity + 1); 
        }
    }

    static List<Location> locations = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        // --- 1. SCOTT LIBRARY ---
        locations.add(new Location(101, "Floor 1", "Scott Library", 50));
        locations.add(new Location(102, "Floor 2", "Scott Library", 50));
        locations.add(new Location(103, "Floor 3", "Scott Library", 50));
        locations.add(new Location(104, "Floor 4", "Scott Library", 50));
        locations.add(new Location(105, "Floor 5", "Scott Library", 50));
        locations.add(new Location(106, "Public Computers", "Scott Library", 30));

        // --- 2. STEACIE LIBRARY ---
        locations.add(new Location(201, "Study Area", "Steacie Library", 40));
        locations.add(new Location(202, "Public Computers", "Steacie Library", 30));

        // --- 3. VARI HALL ---
        locations.add(new Location(301, "Floor 1", "Vari Hall", 60));
        locations.add(new Location(302, "Floor 2", "Vari Hall", 40));

        // --- 4. BERGERON CENTER ---
        locations.add(new Location(401, "Study Space", "Bergeron Center", 50));

        // --- 5. WILLIAM SMALL CENTER ---
        locations.add(new Location(501, "Public Computers", "William Small Center", 50));

        // --- 6. SECOND STUDENT CENTER ---
        locations.add(new Location(601, "Study Area", "Second Student Center", 80));

        // --- 7. ACCESSIBILITY SPACES ---
        locations.add(new Location(701, "Scott Library", "Accessibility Spaces", 10));
        locations.add(new Location(702, "Steacie Library", "Accessibility Spaces", 10));
        locations.add(new Location(703, "Vari Hall", "Accessibility Spaces", 10));
        locations.add(new Location(704, "Bergeron Center", "Accessibility Spaces", 10));
        locations.add(new Location(705, "William Small Center", "Accessibility Spaces", 10));
        locations.add(new Location(706, "Second Student Center", "Accessibility Spaces", 10));

        // Start Server
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/locations", new LocationsHandler());
        server.createContext("/api/vote", new VoteHandler());
        server.setExecutor(null);
        System.out.println("✅ NEXUS Server started on port 8080");
        System.out.println(">> Waiting for ESP32 Connection...");
        server.start();
    }

    static class LocationsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange t) throws IOException {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < locations.size(); i++) {
                Location loc = locations.get(i);
                json.append(String.format("{\"id\":%d,\"name\":\"%s\",\"category\":\"%s\",\"capacity\":%d,\"count\":%d}", 
                    loc.id, loc.name, loc.category, loc.capacity, loc.currentCount));
                if (i < locations.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(t, json.toString());
        }
    }

    static class VoteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange t) throws IOException {
            // Updated: Removed stricter POST check to allow GET from ESP32
            String query = t.getRequestURI().getQuery();
            
            if (query != null) {
                try {
                    String[] params = query.split("&");
                    int id = Integer.parseInt(params[0].split("=")[1]);
                    String type = params[1].split("=")[1];

                    System.out.println(">> Received Vote from ESP32: [ID: " + id + "] [Type: " + type + "]");

                    for (Location loc : locations) {
                        if (loc.id == id) {
                            if (type.equalsIgnoreCase("Busy")) {
                                loc.currentCount = Math.min(loc.capacity, loc.currentCount + 5);
                            } else if (type.equalsIgnoreCase("Quiet")) {
                                loc.currentCount = Math.max(0, loc.currentCount - 5);
                            }
                        }
                    }
                    sendResponse(t, "{\"status\":\"ok\"}");
                } catch (Exception e) {
                    System.out.println("Error parsing vote: " + e.getMessage());
                    sendResponse(t, "{\"status\":\"error\"}");
                }
            } else {
                 sendResponse(t, "{\"status\":\"error\", \"message\":\"No parameters found\"}");
            }
        }
    }

    private static void sendResponse(HttpExchange t, String response) throws IOException {
        t.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        t.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        t.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        t.getResponseHeaders().add("Content-Type", "application/json");
        t.sendResponseHeaders(200, response.length());
        OutputStream os = t.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }
}