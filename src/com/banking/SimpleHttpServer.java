package com.banking;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.math.BigInteger;
import java.util.*;

public class SimpleHttpServer {

    private static HttpServer server;
    private static List<Account> accounts = new ArrayList<>();
    private static Map<String, String> sessions = new HashMap<>();

    public static void main(String[] args) throws IOException {
        server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Load existing data
        loadFromFile();

        // HTML routes
        server.createContext("/", new StaticFileHandler("templates/index.html"));
        server.createContext("/signup", new StaticFileHandler("templates/signup.html"));
        server.createContext("/signin", new StaticFileHandler("templates/signin.html"));
        server.createContext("/dashboard", new StaticFileHandler("templates/dashboard.html"));
        server.createContext("/send-money", new StaticFileHandler("templates/send-money.html"));
        server.createContext("/cashin", new StaticFileHandler("templates/cashin.html"));
        server.createContext("/cashout", new StaticFileHandler("templates/cashout.html"));
        server.createContext("/recharge", new StaticFileHandler("templates/recharge.html"));
        server.createContext("/payment", new StaticFileHandler("templates/payment.html"));
        server.createContext("/profile", new StaticFileHandler("templates/profile.html"));

        // Static files
        server.createContext("/css/", new StaticFileHandler("static/css/"));
        server.createContext("/js/", new StaticFileHandler("static/js/"));

        // API routes
        server.createContext("/api/signup", new SignupHandler());
        server.createContext("/api/signin", new SigninHandler());
        server.createContext("/api/balance", new BalanceHandler());
        server.createContext("/api/sendmoney", new SendMoneyHandler());
        server.createContext("/api/cashin", new CashInHandler());
        server.createContext("/api/cashout", new CashOutHandler());
        server.createContext("/api/recharge", new RechargeHandler());
        server.createContext("/api/payment", new PaymentHandler());
        server.createContext("/api/logout", new LogoutHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("========================================");
        System.out.println("✅ Server started successfully!");
        System.out.println("📍 URL: http://localhost:8080");
        System.out.println("📁 Working Directory: " + System.getProperty("user.dir"));
        System.out.println("========================================");
    }

    // Static file handler
    static class StaticFileHandler implements HttpHandler {
        private String basePath;

        public StaticFileHandler(String basePath) {
            this.basePath = basePath;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String filePath = basePath;

            if (basePath.endsWith("/")) {
                String fileName = path.substring(path.lastIndexOf("/") + 1);
                if (!fileName.isEmpty()) {
                    filePath = basePath + fileName;
                }
            }

            File file = new File(filePath);

            if (file.exists() && !file.isDirectory()) {
                String mimeType = getMimeType(filePath);
                exchange.getResponseHeaders().set("Content-Type", mimeType);
                exchange.sendResponseHeaders(200, file.length());

                try (OutputStream os = exchange.getResponseBody();
                     FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, bytesRead);
                    }
                }
            } else {
                String response = "404 Not Found: " + filePath;
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                System.err.println("File not found: " + filePath);
            }
        }

        private String getMimeType(String filePath) {
            if (filePath.endsWith(".html")) return "text/html; charset=UTF-8";
            if (filePath.endsWith(".css")) return "text/css; charset=UTF-8";
            if (filePath.endsWith(".js")) return "application/javascript; charset=UTF-8";
            return "text/plain";
        }
    }

    // Signup Handler
    // Signup Handler - সম্পূর্ণ ঠিক করা সংস্করণ
    static class SignupHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // CORS headers
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            // Handle preflight request
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    // Read request body correctly
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    System.out.println("📥 Signup request received: " + body);

                    // Simple JSON parsing - কাজ করবে নিশ্চিত
                    String phone = "";
                    String pin = "";

                    // Extract phone
                    int phoneStart = body.indexOf("\"phone\"");
                    if (phoneStart != -1) {
                        phoneStart = body.indexOf("\"", phoneStart + 7) + 1;
                        int phoneEnd = body.indexOf("\"", phoneStart);
                        if (phoneEnd != -1) {
                            phone = body.substring(phoneStart, phoneEnd);
                        }
                    }

                    // Extract pin
                    int pinStart = body.indexOf("\"pin\"");
                    if (pinStart != -1) {
                        pinStart = body.indexOf("\"", pinStart + 5) + 1;
                        int pinEnd = body.indexOf("\"", pinStart);
                        if (pinEnd != -1) {
                            pin = body.substring(pinStart, pinEnd);
                        }
                    }

                    System.out.println("📞 Phone: '" + phone + "'");
                    System.out.println("🔐 PIN: '" + pin + "'");

                    // Validation
                    if (phone == null || phone.isEmpty() || phone.length() != 11 || !phone.startsWith("01")) {
                        String msg = "{\"success\":false,\"message\":\"সঠিক মোবাইল নম্বর দিন (01XXXXXXXXX)\"}";
                        sendResponse(exchange, msg, 400);
                        return;
                    }

                    if (pin == null || pin.isEmpty() || pin.length() != 4) {
                        String msg = "{\"success\":false,\"message\":\"পিন অবশ্যই ৪ ডিজিটের হতে হবে\"}";
                        sendResponse(exchange, msg, 400);
                        return;
                    }

                    // Check if account exists
                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            String msg = "{\"success\":false,\"message\":\"এই নম্বরে ইতিমধ্যে একাউন্ট আছে\"}";
                            sendResponse(exchange, msg, 400);
                            return;
                        }
                    }

                    // Create new account
                    String hashedPin = Utility.hashPin(pin);
                    Account newAccount = new PersonalAccount(phone, hashedPin, new BigInteger("100"));
                    accounts.add(newAccount);
                    saveToFile();

                    System.out.println("✅ Account created for: " + phone);
                    String msg = "{\"success\":true,\"message\":\"একাউন্ট সফলভাবে তৈরি হয়েছে!\"}";
                    sendResponse(exchange, msg, 200);

                } catch (Exception e) {
                    e.printStackTrace();
                    String msg = "{\"success\":false,\"message\":\"সার্ভার এরর: " + e.getMessage() + "\"}";
                    sendResponse(exchange, msg, 500);
                }
            } else {
                String msg = "{\"success\":false,\"message\":\"Method not allowed\"}";
                sendResponse(exchange, msg, 405);
            }
        }
    }

    // Signin Handler
    static class SigninHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    System.out.println("📥 Signin request received: " + body);

                    String phone = extractValue(body, "phone");
                    String pin = extractValue(body, "pin");

                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone) && acc.checkPin(pin)) {
                            String sessionId = UUID.randomUUID().toString();
                            sessions.put(sessionId, phone);

                            String response = String.format(
                                    "{\"success\":true,\"message\":\"লগইন সফল!\",\"data\":{\"sessionId\":\"%s\",\"phone\":\"%s\",\"balance\":%d}}",
                                    sessionId, phone, acc.getBalance()
                            );
                            sendResponse(exchange, response, 200);
                            return;
                        }
                    }

                    sendResponse(exchange, "{\"success\":false,\"message\":\"ফোন নম্বর বা পিন ভুল\"}", 401);
                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, "{\"success\":false,\"message\":\"সার্ভার এরর\"}", 500);
                }
            }
        }
    }

    // Balance Handler
    static class BalanceHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

            if ("GET".equals(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                String phone = extractQueryParam(query, "phone");
                String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                if (isValidSession(sessionId, phone)) {
                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            sendResponse(exchange, String.format("{\"success\":true,\"balance\":%d}", acc.getBalance()), 200);
                            return;
                        }
                    }
                }
                sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
            }
        }
    }

    // Send Money Handler
    static class SendMoneyHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Session-Id");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    String fromPhone = extractValue(body, "fromPhone");
                    String toPhone = extractValue(body, "toPhone");
                    BigInteger amount = new BigInteger(extractValue(body, "amount"));
                    String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                    if (!isValidSession(sessionId, fromPhone)) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
                        return;
                    }

                    Account from = null, to = null;
                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(fromPhone)) from = acc;
                        if (acc.getPhone().equals(toPhone)) to = acc;
                    }

                    if (from == null || to == null) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"একাউন্ট খুঁজে পাওয়া যায়নি\"}", 404);
                        return;
                    }

                    if (from.getBalance().compareTo(amount) >= 0) {
                        from.withdraw(amount);
                        to.deposit(amount);
                        saveToFile();
                        sendResponse(exchange, "{\"success\":true,\"message\":\"টাকা সফলভাবে পাঠানো হয়েছে!\"}", 200);
                    } else {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"পর্যাপ্ত ব্যালেন্স নেই\"}", 400);
                    }
                } catch (Exception e) {
                    sendResponse(exchange, "{\"success\":false,\"message\":\"টাকা পাঠানো ব্যর্থ\"}", 500);
                }
            }
        }
    }

    // Cash In Handler
    static class CashInHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Session-Id");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    String phone = extractValue(body, "phone");
                    BigInteger amount = new BigInteger(extractValue(body, "amount"));
                    String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                    if (!isValidSession(sessionId, phone)) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
                        return;
                    }

                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            acc.deposit(amount);
                            saveToFile();
                            sendResponse(exchange, String.format("{\"success\":true,\"message\":\"ক্যাশ ইন সফল!\",\"newBalance\":%d}", acc.getBalance()), 200);
                            return;
                        }
                    }
                } catch (Exception e) {
                    sendResponse(exchange, "{\"success\":false,\"message\":\"ক্যাশ ইন ব্যর্থ\"}", 500);
                }
            }
        }
    }

    // Cash Out Handler
    static class CashOutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Session-Id");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    String phone = extractValue(body, "phone");
                    BigInteger amount = new BigInteger(extractValue(body, "amount"));
                    String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                    if (!isValidSession(sessionId, phone)) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
                        return;
                    }

                    BigInteger fee = amount.divide(BigInteger.valueOf(100));
                    BigInteger total = amount.add(fee);

                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            if (acc.getBalance().compareTo(total) >= 0) {
                                acc.withdraw(total);
                                saveToFile();
                                sendResponse(exchange, String.format("{\"success\":true,\"message\":\"ক্যাশ আউট সফল!\",\"fee\":%d,\"totalDeducted\":%d,\"newBalance\":%d}", fee, total, acc.getBalance()), 200);
                            } else {
                                sendResponse(exchange, "{\"success\":false,\"message\":\"পর্যাপ্ত ব্যালেন্স নেই\"}", 400);
                            }
                            return;
                        }
                    }
                } catch (Exception e) {
                    sendResponse(exchange, "{\"success\":false,\"message\":\"ক্যাশ আউট ব্যর্থ\"}", 500);
                }
            }
        }
    }

    // Recharge Handler
    static class RechargeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    String phone = extractValue(body, "phone");
                    BigInteger amount = new BigInteger(extractValue(body, "amount"));
                    String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                    if (!isValidSession(sessionId, phone)) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
                        return;
                    }

                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            if (acc.getBalance().compareTo(amount) >= 0) {
                                acc.withdraw(amount);
                                saveToFile();
                                sendResponse(exchange, String.format("{\"success\":true,\"message\":\"রিচার্জ সফল!\",\"newBalance\":%d}", acc.getBalance()), 200);
                            } else {
                                sendResponse(exchange, "{\"success\":false,\"message\":\"পর্যাপ্ত ব্যালেন্স নেই\"}", 400);
                            }
                            return;
                        }
                    }
                } catch (Exception e) {
                    sendResponse(exchange, "{\"success\":false,\"message\":\"রিচার্জ ব্যর্থ\"}", 500);
                }
            }
        }
    }

    // Payment Handler
    static class PaymentHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    StringBuilder requestBody = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        requestBody.append(line);
                    }
                    String body = requestBody.toString();

                    String phone = extractValue(body, "phone");
                    BigInteger amount = new BigInteger(extractValue(body, "amount"));
                    String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");

                    if (!isValidSession(sessionId, phone)) {
                        sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid session\"}", 401);
                        return;
                    }

                    BigInteger fee = amount.divide(BigInteger.valueOf(100));
                    BigInteger total = amount.add(fee);

                    for (Account acc : accounts) {
                        if (acc.getPhone().equals(phone)) {
                            if (acc.getBalance().compareTo(total) >= 0) {
                                acc.withdraw(total);
                                saveToFile();
                                sendResponse(exchange, "{\"success\":true,\"message\":\"পেমেন্ট সফল!\"}", 200);
                            } else {
                                sendResponse(exchange, "{\"success\":false,\"message\":\"পর্যাপ্ত ব্যালেন্স নেই\"}", 400);
                            }
                            return;
                        }
                    }
                } catch (Exception e) {
                    sendResponse(exchange, "{\"success\":false,\"message\":\"পেমেন্ট ব্যর্থ\"}", 500);
                }
            }
        }
    }

    // Logout Handler
    static class LogoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

            if ("POST".equals(exchange.getRequestMethod())) {
                String sessionId = exchange.getRequestHeaders().getFirst("Session-Id");
                sessions.remove(sessionId);
                sendResponse(exchange, "{\"success\":true,\"message\":\"লগআউট সফল!\"}", 200);
            }
        }
    }

    // Helper Methods
    private static void sendResponse(HttpExchange exchange, String response, int statusCode) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, response.getBytes("UTF-8").length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response.getBytes("UTF-8"));
        }
        System.out.println("📤 Response (" + statusCode + "): " + response);
    }

    private static String extractValue(String json, String key) {
        if (json == null || json.isEmpty()) return "";
        String searchKey = "\"" + key + "\":\"";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1) {
            searchKey = "\"" + key + "\":";
            startIndex = json.indexOf(searchKey);
            if (startIndex == -1) return "";
            startIndex += searchKey.length();
            int endIndex = json.indexOf(",", startIndex);
            if (endIndex == -1) endIndex = json.indexOf("}", startIndex);
            if (endIndex == -1) return "";
            return json.substring(startIndex, endIndex).trim();
        }
        startIndex += searchKey.length();
        int endIndex = json.indexOf("\"", startIndex);
        if (endIndex == -1) return "";
        return json.substring(startIndex, endIndex);
    }

    private static String extractQueryParam(String query, String key) {
        if (query == null) return "";
        String[] params = query.split("&");
        for (String param : params) {
            String[] pair = param.split("=");
            if (pair.length == 2 && pair[0].equals(key)) {
                return pair[1];
            }
        }
        return "";
    }

    private static boolean isValidSession(String sessionId, String phone) {
        if (sessionId == null) return false;
        String sessionPhone = sessions.get(sessionId);
        return sessionPhone != null && sessionPhone.equals(phone);
    }

    private static void loadFromFile() {
        File file = new File("data.txt");
        if (!file.exists()) {
            System.out.println("📁 data.txt not found, starting with empty accounts");
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(",");
                if (p.length == 3) {
                    accounts.add(new PersonalAccount(p[0], p[1], new BigInteger(p[2])));
                    System.out.println("📂 Loaded account: " + p[0]);
                }
            }
            System.out.println("📂 Loaded " + accounts.size() + " accounts");
        } catch (Exception e) {
            System.out.println("Error loading data: " + e.getMessage());
        }
    }

    private static void saveToFile() {
        try (FileWriter fw = new FileWriter("data.txt")) {
            for (Account acc : accounts) {
                fw.write(acc.getPhone() + "," + acc.getPin() + "," + acc.getBalance() + "\n");
            }
            System.out.println("💾 Saved " + accounts.size() + " accounts");
        } catch (Exception e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }
}