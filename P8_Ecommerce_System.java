// #8
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class P8_Ecommerce_System {
    static final long GST_PERCENT = 18;
    static final long DELIVERY_FEE_PAISE = 7900;
    static final long FREE_DELIVERY_THRESHOLD_PAISE = 99900;
    static final long LOW_STOCK_THRESHOLD = 5;

    enum Category {
        ELECTRONICS, HOME, FITNESS, BOOKS, FASHION
    }

    enum OrderStatus {
        PLACED, CANCELLED
    }

    static final class Product {
        final int id;
        final String name;
        final Category category;
        final long pricePaise;
        final String description;
        int stock;
        long ratingTenthsTotal;
        int ratingCount;
        int unitsSold;

        Product(int id, String name, Category category, long pricePaise, int stock,
                int ratingTenths, int ratingCount, String description) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.pricePaise = pricePaise;
            this.stock = stock;
            this.ratingTenthsTotal = (long) ratingTenths * ratingCount;
            this.ratingCount = ratingCount;
            this.description = description;
        }

        double averageRating() {
            if (ratingCount == 0) {
                return 0.0;
            }
            return ratingTenthsTotal / (10.0 * ratingCount);
        }

        void addReview(int rating) {
            ratingTenthsTotal += rating * 10L;
            ratingCount++;
        }
    }

    static final class Customer {
        final String name;
        final String email;
        final Set<Integer> wishlist = new LinkedHashSet<>();

        Customer(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }

    static final class CartItem {
        final Product product;
        int quantity;

        CartItem(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }

        long lineTotalPaise() {
            return product.pricePaise * quantity;
        }
    }

    static final class Cart {
        final Map<Integer, CartItem> items = new LinkedHashMap<>();
        String couponCode = "";

        boolean isEmpty() {
            return items.isEmpty();
        }

        long subtotalPaise() {
            long total = 0;
            for (CartItem item : items.values()) {
                total += item.lineTotalPaise();
            }
            return total;
        }

        void clear() {
            items.clear();
            couponCode = "";
        }
    }

    static final class Coupon {
        final String code;
        final int percentOff;
        final long flatOffPaise;
        final long minimumSubtotalPaise;
        final long maximumDiscountPaise;
        final LocalDate expiryDate;

        Coupon(String code, int percentOff, long flatOffPaise, long minimumSubtotalPaise,
                long maximumDiscountPaise, LocalDate expiryDate) {
            this.code = code;
            this.percentOff = percentOff;
            this.flatOffPaise = flatOffPaise;
            this.minimumSubtotalPaise = minimumSubtotalPaise;
            this.maximumDiscountPaise = maximumDiscountPaise;
            this.expiryDate = expiryDate;
        }

        boolean isExpired(LocalDate today) {
            return today.isAfter(expiryDate);
        }

        long discountPaise(long subtotalPaise) {
            long discount;
            if (percentOff > 0) {
                discount = roundHalfUp(subtotalPaise * percentOff, 100);
            } else {
                discount = flatOffPaise;
            }
            if (maximumDiscountPaise > 0) {
                discount = Math.min(discount, maximumDiscountPaise);
            }
            return Math.min(discount, subtotalPaise);
        }
    }

    static final class OrderItem {
        final int productId;
        final String productName;
        final long unitPricePaise;
        final int quantity;

        OrderItem(Product product, int quantity) {
            this.productId = product.id;
            this.productName = product.name;
            this.unitPricePaise = product.pricePaise;
            this.quantity = quantity;
        }

        long lineTotalPaise() {
            return unitPricePaise * quantity;
        }
    }

    static final class Order {
        final String id;
        final String customerName;
        final LocalDate orderDate;
        final List<OrderItem> items;
        final String couponCode;
        final long subtotalPaise;
        final long discountPaise;
        final long gstPaise;
        final long deliveryPaise;
        final long totalPaise;
        OrderStatus status;

        Order(String id, String customerName, List<OrderItem> items, String couponCode,
                long subtotalPaise, long discountPaise, long gstPaise,
                long deliveryPaise, long totalPaise) {
            this.id = id;
            this.customerName = customerName;
            this.orderDate = LocalDate.now();
            this.items = items;
            this.couponCode = couponCode;
            this.subtotalPaise = subtotalPaise;
            this.discountPaise = discountPaise;
            this.gstPaise = gstPaise;
            this.deliveryPaise = deliveryPaise;
            this.totalPaise = totalPaise;
            this.status = OrderStatus.PLACED;
        }
    }

    static final class PriceBreakdown {
        final long subtotalPaise;
        final long discountPaise;
        final long taxablePaise;
        final long gstPaise;
        final long deliveryPaise;
        final long totalPaise;

        PriceBreakdown(long subtotalPaise, long discountPaise, long taxablePaise,
                long gstPaise, long deliveryPaise, long totalPaise) {
            this.subtotalPaise = subtotalPaise;
            this.discountPaise = discountPaise;
            this.taxablePaise = taxablePaise;
            this.gstPaise = gstPaise;
            this.deliveryPaise = deliveryPaise;
            this.totalPaise = totalPaise;
        }
    }

    static final class CatalogRepository {
        final Map<Integer, Product> products = new LinkedHashMap<>();
        int nextProductId = 201;

        void add(Product product) {
            products.put(product.id, product);
            if (product.id >= nextProductId) {
                nextProductId = product.id + 1;
            }
        }

        Product byId(int id) {
            return products.get(id);
        }

        List<Product> all() {
            return new ArrayList<>(products.values());
        }

        List<Product> search(String text) {
            String needle = text.toLowerCase(Locale.ROOT);
            List<Product> matches = new ArrayList<>();
            for (Product product : products.values()) {
                if (product.name.toLowerCase(Locale.ROOT).contains(needle)
                        || product.category.name().toLowerCase(Locale.ROOT).contains(needle)
                        || product.description.toLowerCase(Locale.ROOT).contains(needle)) {
                    matches.add(product);
                }
            }
            return matches;
        }

        List<Product> byCategory(Category category) {
            List<Product> matches = new ArrayList<>();
            for (Product product : products.values()) {
                if (product.category == category) {
                    matches.add(product);
                }
            }
            return matches;
        }
    }

    static final class Store {
        final CatalogRepository catalog = new CatalogRepository();
        final Map<String, Coupon> coupons = new LinkedHashMap<>();
        final List<Order> orders = new ArrayList<>();
        final Customer customer = new Customer("Prince", "prince@example.com");
        final Cart cart = new Cart();
        int nextOrderNumber = 1001;

        Store() {
            seedCatalog();
            seedCoupons();
        }

        void seedCatalog() {
            catalog.add(new Product(101, "Wireless Headphones", Category.ELECTRONICS, 249900, 25, 45, 120,
                    "Bluetooth over-ear headphones with noise reduction."));
            catalog.add(new Product(102, "Smart Watch", Category.ELECTRONICS, 399900, 18, 44, 86,
                    "Fitness tracking, heart rate, and notifications."));
            catalog.add(new Product(103, "Bluetooth Speaker", Category.ELECTRONICS, 149900, 30, 43, 64,
                    "Portable speaker with 12 hours of play time."));
            catalog.add(new Product(104, "Mechanical Keyboard", Category.ELECTRONICS, 279900, 12, 47, 52,
                    "Hot-swappable switches and aluminium frame."));
            catalog.add(new Product(105, "Laptop Stand", Category.HOME, 129900, 40, 42, 38,
                    "Adjustable aluminium stand for desks."));
            catalog.add(new Product(106, "Desk Lamp", Category.HOME, 99900, 22, 41, 29,
                    "LED lamp with three brightness levels."));
            catalog.add(new Product(107, "Air Fryer", Category.HOME, 549900, 8, 46, 73,
                    "5 litre air fryer with preset cooking modes."));
            catalog.add(new Product(108, "Coffee Maker", Category.HOME, 329900, 10, 44, 47,
                    "Drip coffee maker with a 1.2 litre carafe."));
            catalog.add(new Product(109, "Yoga Mat", Category.FITNESS, 79900, 50, 43, 91,
                    "6 mm anti-skid exercise mat."));
            catalog.add(new Product(110, "Dumbbell Set", Category.FITNESS, 189900, 15, 46, 58,
                    "Adjustable dumbbells from 2 kg to 10 kg."));
            catalog.add(new Product(111, "Steel Water Bottle", Category.FITNESS, 49900, 80, 42, 140,
                    "1 litre insulated steel bottle."));
            catalog.add(new Product(112, "Running Shoes", Category.FASHION, 299900, 20, 45, 67,
                    "Lightweight mesh running shoes."));
            catalog.add(new Product(113, "Travel Backpack", Category.FASHION, 159900, 28, 44, 44,
                    "30 litre water-resistant backpack with laptop sleeve."));
            catalog.add(new Product(114, "Java Programming Book", Category.BOOKS, 89900, 35, 48, 112,
                    "Core Java, OOP, collections, and concurrency."));
            catalog.add(new Product(115, "Data Structures Book", Category.BOOKS, 74900, 5, 47, 63,
                    "Algorithms and data structures with worked examples."));
        }

        void seedCoupons() {
            coupons.put("WELCOME10", new Coupon("WELCOME10", 10, 0, 0, 100000,
                    LocalDate.now().plusYears(1)));
            coupons.put("SAVE500", new Coupon("SAVE500", 0, 50000, 300000, 0,
                    LocalDate.now().plusYears(1)));
            coupons.put("FEST20", new Coupon("FEST20", 20, 0, 500000, 150000,
                    LocalDate.now().plusYears(1)));
            coupons.put("OLDCODE", new Coupon("OLDCODE", 15, 0, 0, 50000,
                    LocalDate.now().minusDays(1)));
        }

        String addToCart(int productId, int quantity) {
            Product product = catalog.byId(productId);
            if (product == null) {
                return "Product " + productId + " was not found.";
            }
            if (quantity <= 0) {
                return "Quantity must be at least 1.";
            }
            CartItem existing = cart.items.get(productId);
            int requested = quantity + (existing == null ? 0 : existing.quantity);
            if (requested > product.stock) {
                return "Only " + product.stock + " unit(s) of " + product.name
                        + " are in stock, so " + requested + " cannot be added.";
            }
            if (existing == null) {
                cart.items.put(productId, new CartItem(product, quantity));
            } else {
                existing.quantity = requested;
            }
            return product.name + " x " + quantity + " added to cart.";
        }

        String updateCartQuantity(int productId, int quantity) {
            CartItem item = cart.items.get(productId);
            if (item == null) {
                return "Product " + productId + " is not in the cart.";
            }
            if (quantity < 0) {
                return "Quantity cannot be negative.";
            }
            if (quantity == 0) {
                cart.items.remove(productId);
                return item.product.name + " removed from cart.";
            }
            if (quantity > item.product.stock) {
                return "Only " + item.product.stock + " unit(s) of "
                        + item.product.name + " are in stock.";
            }
            item.quantity = quantity;
            return item.product.name + " quantity set to " + quantity + ".";
        }

        String applyCoupon(String code) {
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            Coupon coupon = coupons.get(normalized);
            if (coupon == null) {
                return "Coupon " + normalized + " is not valid.";
            }
            if (coupon.isExpired(LocalDate.now())) {
                return "Coupon " + normalized + " expired on " + coupon.expiryDate + ".";
            }
            if (cart.isEmpty()) {
                return "Add items to the cart before applying a coupon.";
            }
            if (cart.subtotalPaise() < coupon.minimumSubtotalPaise) {
                return "Coupon " + normalized + " needs a subtotal of at least "
                        + money(coupon.minimumSubtotalPaise) + ".";
            }
            cart.couponCode = normalized;
            return "Coupon " + normalized + " applied. Discount: "
                    + money(coupon.discountPaise(cart.subtotalPaise())) + ".";
        }

        PriceBreakdown priceCart() {
            long subtotal = cart.subtotalPaise();
            long discount = 0;
            Coupon coupon = coupons.get(cart.couponCode);
            if (coupon != null && !coupon.isExpired(LocalDate.now())
                    && subtotal >= coupon.minimumSubtotalPaise) {
                discount = coupon.discountPaise(subtotal);
            }
            long taxable = subtotal - discount;
            long gst = roundHalfUp(taxable * GST_PERCENT, 100);
            long delivery = taxable == 0 || taxable >= FREE_DELIVERY_THRESHOLD_PAISE
                    ? 0 : DELIVERY_FEE_PAISE;
            return new PriceBreakdown(subtotal, discount, taxable, gst, delivery,
                    taxable + gst + delivery);
        }

        Order checkout() {
            if (cart.isEmpty()) {
                return null;
            }
            for (CartItem item : cart.items.values()) {
                if (item.quantity > item.product.stock) {
                    return null;
                }
            }
            PriceBreakdown price = priceCart();
            List<OrderItem> orderItems = new ArrayList<>();
            for (CartItem item : cart.items.values()) {
                item.product.stock -= item.quantity;
                item.product.unitsSold += item.quantity;
                orderItems.add(new OrderItem(item.product, item.quantity));
            }
            Order order = new Order("ORD-" + nextOrderNumber, customer.name, orderItems,
                    cart.couponCode, price.subtotalPaise, price.discountPaise,
                    price.gstPaise, price.deliveryPaise, price.totalPaise);
            nextOrderNumber++;
            orders.add(order);
            cart.clear();
            return order;
        }

        String cancelOrder(String orderId) {
            for (Order order : orders) {
                if (order.id.equalsIgnoreCase(orderId.trim())) {
                    if (order.status == OrderStatus.CANCELLED) {
                        return "Order " + order.id + " is already cancelled.";
                    }
                    for (OrderItem item : order.items) {
                        Product product = catalog.byId(item.productId);
                        if (product != null) {
                            product.stock += item.quantity;
                            product.unitsSold -= item.quantity;
                        }
                    }
                    order.status = OrderStatus.CANCELLED;
                    return "Order " + order.id + " cancelled. Stock restored.";
                }
            }
            return "Order " + orderId + " was not found.";
        }

        long revenuePaise() {
            long revenue = 0;
            for (Order order : orders) {
                if (order.status == OrderStatus.PLACED) {
                    revenue += order.totalPaise;
                }
            }
            return revenue;
        }
    }

    static long roundHalfUp(long numerator, long denominator) {
        return (numerator + denominator / 2) / denominator;
    }

    static String money(long paise) {
        long rupees = paise / 100;
        long remainder = Math.abs(paise % 100);
        return "Rs " + rupees + "." + (remainder < 10 ? "0" : "") + remainder;
    }

    static final class InputClosedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    static final class Console {
        final BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));

        String readLine(String prompt) {
            System.out.print(prompt);
            try {
                String line = reader.readLine();
                if (line == null) {
                    throw new InputClosedException();
                }
                return line.trim();
            } catch (IOException e) {
                throw new InputClosedException();
            }
        }

        int readInt(String prompt) {
            while (true) {
                String text = readLine(prompt);
                try {
                    return Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    System.out.println("Please enter a whole number.");
                }
            }
        }

        long readMoneyPaise(String prompt) {
            while (true) {
                String text = readLine(prompt);
                try {
                    double rupees = Double.parseDouble(text);
                    if (rupees <= 0) {
                        System.out.println("Price must be greater than zero.");
                    } else {
                        return Math.round(rupees * 100.0);
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Please enter a price such as 499 or 499.50.");
                }
            }
        }
    }

    static void printProduct(Product product) {
        System.out.printf(Locale.ROOT, "%d | %s | %s | %s | stock %d | rating %.1f (%d reviews)%n",
                product.id, product.name, product.category, money(product.pricePaise),
                product.stock, product.averageRating(), product.ratingCount);
    }

    static void printProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products matched.");
            return;
        }
        for (Product product : products) {
            printProduct(product);
        }
    }

    static void printCart(Store store) {
        if (store.cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }
        for (CartItem item : store.cart.items.values()) {
            System.out.println(item.product.id + " | " + item.product.name + " x "
                    + item.quantity + " | " + money(item.product.pricePaise)
                    + " each | " + money(item.lineTotalPaise()));
        }
        PriceBreakdown price = store.priceCart();
        System.out.println("Subtotal: " + money(price.subtotalPaise));
        if (!store.cart.couponCode.isEmpty()) {
            System.out.println("Coupon: " + store.cart.couponCode
                    + " | Discount: -" + money(price.discountPaise));
        }
        System.out.println("GST (18% after discount): " + money(price.gstPaise));
        System.out.println("Delivery: " + (price.deliveryPaise == 0
                ? "Free" : money(price.deliveryPaise)));
        System.out.println("Total: " + money(price.totalPaise));
    }

    static void printInvoice(Order order) {
        System.out.println("Invoice for order " + order.id + " | " + order.orderDate
                + " | " + order.customerName + " | " + order.status);
        for (OrderItem item : order.items) {
            System.out.println(item.productId + " | " + item.productName + " x "
                    + item.quantity + " | " + money(item.unitPricePaise)
                    + " each | " + money(item.lineTotalPaise()));
        }
        System.out.println("Subtotal: " + money(order.subtotalPaise));
        if (!order.couponCode.isEmpty()) {
            System.out.println("Coupon: " + order.couponCode
                    + " | Discount: -" + money(order.discountPaise));
        }
        System.out.println("GST (18% after discount): " + money(order.gstPaise));
        System.out.println("Delivery: " + (order.deliveryPaise == 0
                ? "Free" : money(order.deliveryPaise)));
        System.out.println("Total paid: " + money(order.totalPaise));
    }

    static void printStatistics(Store store) {
        long placed = store.orders.stream()
                .filter(order -> order.status == OrderStatus.PLACED).count();
        long cancelled = store.orders.size() - placed;
        System.out.println("Orders placed: " + placed);
        System.out.println("Orders cancelled: " + cancelled);
        System.out.println("Revenue from placed orders: " + money(store.revenuePaise()));
        Product top = null;
        for (Product product : store.catalog.all()) {
            if (top == null || product.unitsSold > top.unitsSold) {
                top = product;
            }
        }
        if (top != null && top.unitsSold > 0) {
            System.out.println("Top product: " + top.name + " (" + top.unitsSold + " sold)");
        } else {
            System.out.println("Top product: none sold yet");
        }
        System.out.println("Low stock alerts (stock " + LOW_STOCK_THRESHOLD + " or less):");
        boolean anyLow = false;
        for (Product product : store.catalog.all()) {
            if (product.stock <= LOW_STOCK_THRESHOLD) {
                System.out.println(product.id + " | " + product.name
                        + " | stock " + product.stock);
                anyLow = true;
            }
        }
        if (!anyLow) {
            System.out.println("None.");
        }
    }

    static boolean check(String label, boolean condition) {
        System.out.println((condition ? "PASS " : "FAIL ") + label);
        return condition;
    }

    static int selfTest() {
        boolean ok = true;
        Store store = new Store();
        ok &= check("catalog has 15 products", store.catalog.all().size() == 15);
        System.out.println(store.addToCart(101, 2));
        System.out.println(store.addToCart(111, 1));
        ok &= check("subtotal 2 x 2499.00 + 499.00 = Rs 5497.00",
                store.cart.subtotalPaise() == 549700);
        System.out.println(store.applyCoupon("WELCOME10"));
        PriceBreakdown price = store.priceCart();
        ok &= check("WELCOME10 discount is Rs 549.70", price.discountPaise == 54970);
        ok &= check("taxable amount is Rs 4947.30", price.taxablePaise == 494730);
        ok &= check("GST 18 percent is Rs 890.51", price.gstPaise == 89051);
        ok &= check("delivery is free at or above Rs 999.00", price.deliveryPaise == 0);
        ok &= check("total is Rs 5837.81", price.totalPaise == 583781);
        int headphonesBefore = store.catalog.byId(101).stock;
        Order order = store.checkout();
        ok &= check("checkout creates ORD-1001", order != null && order.id.equals("ORD-1001"));
        ok &= check("stock decremented by 2",
                store.catalog.byId(101).stock == headphonesBefore - 2);
        ok &= check("cart cleared after checkout", store.cart.isEmpty());
        System.out.println(store.cancelOrder("ORD-1001"));
        ok &= check("cancel restores stock",
                store.catalog.byId(101).stock == headphonesBefore);
        ok &= check("cancelled order adds no revenue", store.revenuePaise() == 0);
        String overStock = store.addToCart(115, 6);
        System.out.println(overStock);
        ok &= check("out of stock quantity rejected",
                overStock.contains("Only 5") && store.cart.isEmpty());
        System.out.println(store.addToCart(111, 1));
        String save500 = store.applyCoupon("SAVE500");
        System.out.println(save500);
        ok &= check("SAVE500 rejected below Rs 3000.00 subtotal",
                save500.contains("at least Rs 3000.00"));
        String expired = store.applyCoupon("OLDCODE");
        System.out.println(expired);
        ok &= check("expired coupon rejected", expired.contains("expired"));
        String invalid = store.applyCoupon("NOPE123");
        System.out.println(invalid);
        ok &= check("invalid coupon rejected", invalid.contains("not valid"));
        PriceBreakdown small = store.priceCart();
        ok &= check("small cart GST is Rs 89.82", small.gstPaise == 8982);
        ok &= check("small cart delivery is Rs 79.00", small.deliveryPaise == 7900);
        ok &= check("small cart total is Rs 667.82", small.totalPaise == 66782);
        System.out.println(ok ? "SELFTEST PASS" : "SELFTEST FAIL");
        return ok ? 0 : 1;
    }

    static void printMenu() {
        System.out.println();
        System.out.println("P8 E-commerce System");
        System.out.println("Prices include no hidden charges. GST is 18 percent after discount.");
        System.out.println("Delivery is Rs 79.00, free when the discounted subtotal is Rs 999.00 or more.");
        System.out.println("Coupons: WELCOME10, SAVE500, FEST20.");
        System.out.println("1. Browse catalog");
        System.out.println("2. Search products");
        System.out.println("3. Filter by category");
        System.out.println("4. Sort catalog");
        System.out.println("5. View product details");
        System.out.println("6. Add to cart");
        System.out.println("7. View cart");
        System.out.println("8. Update cart quantity or remove item");
        System.out.println("9. Apply coupon");
        System.out.println("10. Checkout");
        System.out.println("11. Order history");
        System.out.println("12. Cancel order");
        System.out.println("13. Wishlist");
        System.out.println("14. Add product review");
        System.out.println("15. Admin: add product");
        System.out.println("16. Admin: restock product");
        System.out.println("17. Sales statistics");
        System.out.println("0. Exit");
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("selftest")) {
            System.exit(selfTest());
        }
        Store store = new Store();
        Console console = new Console();
        try {
            while (true) {
                printMenu();
                int choice = console.readInt("Choose an option: ");
                switch (choice) {
                    case 0 -> {
                        System.out.println("Thank you for shopping.");
                        return;
                    }
                    case 1 -> printProducts(store.catalog.all());
                    case 2 -> {
                        String text = console.readLine("Search text: ");
                        printProducts(store.catalog.search(text));
                    }
                    case 3 -> {
                        System.out.println("Categories: ELECTRONICS, HOME, FITNESS, BOOKS, FASHION");
                        String text = console.readLine("Category: ").toUpperCase(Locale.ROOT);
                        try {
                            printProducts(store.catalog.byCategory(Category.valueOf(text)));
                        } catch (IllegalArgumentException e) {
                            System.out.println("Unknown category: " + text);
                        }
                    }
                    case 4 -> {
                        System.out.println("1. Price low to high");
                        System.out.println("2. Price high to low");
                        System.out.println("3. Rating high to low");
                        int sortChoice = console.readInt("Sort option: ");
                        List<Product> sorted = store.catalog.all();
                        if (sortChoice == 1) {
                            sorted.sort(Comparator.comparingLong(p -> p.pricePaise));
                            printProducts(sorted);
                        } else if (sortChoice == 2) {
                            sorted.sort(Comparator.comparingLong(
                                    (Product p) -> p.pricePaise).reversed());
                            printProducts(sorted);
                        } else if (sortChoice == 3) {
                            sorted.sort(Comparator.comparingDouble(
                                    Product::averageRating).reversed());
                            printProducts(sorted);
                        } else {
                            System.out.println("Unknown sort option.");
                        }
                    }
                    case 5 -> {
                        int id = console.readInt("Product id: ");
                        Product product = store.catalog.byId(id);
                        if (product == null) {
                            System.out.println("Product " + id + " was not found.");
                        } else {
                            printProduct(product);
                            System.out.println(product.description);
                        }
                    }
                    case 6 -> {
                        int id = console.readInt("Product id: ");
                        int quantity = console.readInt("Quantity: ");
                        System.out.println(store.addToCart(id, quantity));
                    }
                    case 7 -> printCart(store);
                    case 8 -> {
                        int id = console.readInt("Product id in cart: ");
                        int quantity = console.readInt("New quantity, 0 removes it: ");
                        System.out.println(store.updateCartQuantity(id, quantity));
                    }
                    case 9 -> {
                        String code = console.readLine("Coupon code: ");
                        System.out.println(store.applyCoupon(code));
                    }
                    case 10 -> {
                        if (store.cart.isEmpty()) {
                            System.out.println("Your cart is empty. Add items before checkout.");
                        } else {
                            printCart(store);
                            String confirm = console.readLine("Confirm checkout? yes/no: ");
                            if (confirm.equalsIgnoreCase("yes")) {
                                Order order = store.checkout();
                                if (order == null) {
                                    System.out.println("Checkout failed because stock changed.");
                                } else {
                                    System.out.println("Order placed successfully.");
                                    printInvoice(order);
                                }
                            } else {
                                System.out.println("Checkout cancelled. Cart kept.");
                            }
                        }
                    }
                    case 11 -> {
                        if (store.orders.isEmpty()) {
                            System.out.println("No orders yet.");
                        } else {
                            for (Order order : store.orders) {
                                printInvoice(order);
                                System.out.println();
                            }
                        }
                    }
                    case 12 -> {
                        String orderId = console.readLine("Order id: ");
                        System.out.println(store.cancelOrder(orderId));
                    }
                    case 13 -> {
                        System.out.println("1. View wishlist");
                        System.out.println("2. Add to wishlist");
                        System.out.println("3. Remove from wishlist");
                        int wishChoice = console.readInt("Wishlist option: ");
                        if (wishChoice == 1) {
                            if (store.customer.wishlist.isEmpty()) {
                                System.out.println("Wishlist is empty.");
                            } else {
                                for (int id : store.customer.wishlist) {
                                    Product product = store.catalog.byId(id);
                                    if (product != null) {
                                        printProduct(product);
                                    }
                                }
                            }
                        } else if (wishChoice == 2 || wishChoice == 3) {
                            int id = console.readInt("Product id: ");
                            Product product = store.catalog.byId(id);
                            if (product == null) {
                                System.out.println("Product " + id + " was not found.");
                            } else if (wishChoice == 2) {
                                store.customer.wishlist.add(id);
                                System.out.println(product.name + " added to wishlist.");
                            } else {
                                store.customer.wishlist.remove(id);
                                System.out.println(product.name + " removed from wishlist.");
                            }
                        } else {
                            System.out.println("Unknown wishlist option.");
                        }
                    }
                    case 14 -> {
                        int id = console.readInt("Product id: ");
                        Product product = store.catalog.byId(id);
                        if (product == null) {
                            System.out.println("Product " + id + " was not found.");
                        } else {
                            int rating = console.readInt("Rating from 1 to 5: ");
                            if (rating < 1 || rating > 5) {
                                System.out.println("Rating must be between 1 and 5.");
                            } else {
                                String review = console.readLine("Review text: ");
                                product.addReview(rating);
                                System.out.printf(Locale.ROOT,
                                        "Review saved for %s: %d stars, %s. New average %.2f from %d reviews.%n",
                                        product.name, rating, review,
                                        product.averageRating(), product.ratingCount);
                            }
                        }
                    }
                    case 15 -> {
                        String nameText = console.readLine("Product name: ");
                        System.out.println("Categories: ELECTRONICS, HOME, FITNESS, BOOKS, FASHION");
                        String categoryText = console.readLine("Category: ")
                                .toUpperCase(Locale.ROOT);
                        try {
                            Category category = Category.valueOf(categoryText);
                            long price = console.readMoneyPaise("Price in Rs: ");
                            int stock = console.readInt("Initial stock: ");
                            String description = console.readLine("Description: ");
                            if (nameText.isEmpty() || stock < 0) {
                                System.out.println("Name is required and stock cannot be negative.");
                            } else {
                                Product product = new Product(store.catalog.nextProductId,
                                        nameText, category, price, stock, 0, 0, description);
                                store.catalog.add(product);
                                System.out.println("Product added:");
                                printProduct(product);
                            }
                        } catch (IllegalArgumentException e) {
                            System.out.println("Unknown category: " + categoryText);
                        }
                    }
                    case 16 -> {
                        int id = console.readInt("Product id: ");
                        Product product = store.catalog.byId(id);
                        if (product == null) {
                            System.out.println("Product " + id + " was not found.");
                        } else {
                            int quantity = console.readInt("Units to add: ");
                            if (quantity <= 0) {
                                System.out.println("Units to add must be at least 1.");
                            } else {
                                product.stock += quantity;
                                System.out.println(product.name + " stock is now "
                                        + product.stock + ".");
                            }
                        }
                    }
                    case 17 -> printStatistics(store);
                    default -> System.out.println("Unknown option. Choose from 0 to 17.");
                }
            }
        } catch (InputClosedException e) {
            System.out.println("Input closed. Exiting.");
        }
    }
}
