// #10
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public class P10_Hotel_Booking_System {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final long TAX_PERCENT = 12L;
    private static final Path DATA_FILE = Path.of("hotel-data.csv");

    enum RoomType {
        STANDARD(299900L, 2, "Wi-Fi, TV, air conditioning, work desk"),
        DELUXE(499900L, 3, "Wi-Fi, TV, air conditioning, minibar, city view, bathtub"),
        SUITE(899900L, 4, "Wi-Fi, TV, air conditioning, living room, minibar, lounge access, bathtub"),
        FAMILY(649900L, 5, "Wi-Fi, TV, air conditioning, two beds, kids stay free, board games");

        final long basePaise;
        final int capacity;
        final String amenities;

        RoomType(long basePaise, int capacity, String amenities) {
            this.basePaise = basePaise;
            this.capacity = capacity;
            this.amenities = amenities;
        }
    }

    enum RoomStatus {
        AVAILABLE, OCCUPIED, CLEANING, MAINTENANCE
    }

    enum ReservationStatus {
        CONFIRMED, CHECKED_IN, COMPLETED, CANCELLED, NO_SHOW
    }

    enum Channel {
        DIRECT(0), OTA(18), WALK_IN(0), CORPORATE(10);

        final int commissionPercent;

        Channel(int commissionPercent) {
            this.commissionPercent = commissionPercent;
        }
    }

    enum LoyaltyTier {
        MEMBER(0, 0), SILVER(500, 3), GOLD(2000, 7), PLATINUM(5000, 12);

        final int minPoints;
        final int discountPercent;

        LoyaltyTier(int minPoints, int discountPercent) {
            this.minPoints = minPoints;
            this.discountPercent = discountPercent;
        }

        static LoyaltyTier of(int points) {
            LoyaltyTier tier = MEMBER;
            for (LoyaltyTier candidate : values()) {
                if (points >= candidate.minPoints) {
                    tier = candidate;
                }
            }
            return tier;
        }
    }

    enum ServiceType {
        BREAKFAST(49900L, true, true),
        SPA(149900L, false, false),
        AIRPORT_TRANSFER(99900L, false, false),
        EXTRA_BED(79900L, true, false),
        LATE_CHECKOUT(99900L, false, false);

        final long pricePaise;
        final boolean perNight;
        final boolean perGuest;

        ServiceType(long pricePaise, boolean perNight, boolean perGuest) {
            this.pricePaise = pricePaise;
            this.perNight = perNight;
            this.perGuest = perGuest;
        }
    }

    static final class Room {
        final int number;
        final RoomType type;
        final int floor;
        RoomStatus status;

        Room(int number, RoomType type, int floor) {
            this.number = number;
            this.type = type;
            this.floor = floor;
            this.status = RoomStatus.AVAILABLE;
        }
    }

    static final class Guest {
        final int id;
        final String name;
        final String email;
        final String phone;
        int loyaltyPoints;
        int lifetimeNights;
        int completedStays;

        Guest(int id, String name, String email, String phone) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.loyaltyPoints = 0;
            this.lifetimeNights = 0;
            this.completedStays = 0;
        }

        LoyaltyTier tier() {
            return LoyaltyTier.of(loyaltyPoints);
        }
    }

    static final class Reservation {
        final int id;
        final int guestId;
        int roomNumber;
        LocalDate checkIn;
        LocalDate checkOut;
        final int guests;
        ReservationStatus status;
        final EnumSet<ServiceType> services;
        long paidPaise;
        long cancellationFeePaise;
        Channel channel;
        int groupId;
        int floorPreference;
        long lockedRoomPaise;
        long pointsRedeemedPaise;
        int pointsRedeemed;
        int pointsEarned;
        LocalDate bookedOn;
        String priceExplanation;

        Reservation(int id, int guestId, int roomNumber, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services) {
            this.id = id;
            this.guestId = guestId;
            this.roomNumber = roomNumber;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.guests = guests;
            this.status = ReservationStatus.CONFIRMED;
            this.services = services;
            this.paidPaise = 0L;
            this.cancellationFeePaise = 0L;
            this.channel = Channel.DIRECT;
            this.groupId = 0;
            this.floorPreference = 0;
            this.lockedRoomPaise = 0L;
            this.pointsRedeemedPaise = 0L;
            this.pointsRedeemed = 0;
            this.pointsEarned = 0;
            this.bookedOn = checkIn;
            this.priceExplanation = "";
        }

        long nights() {
            return ChronoUnit.DAYS.between(checkIn, checkOut);
        }

        boolean active() {
            return status == ReservationStatus.CONFIRMED || status == ReservationStatus.CHECKED_IN;
        }

        boolean overlaps(LocalDate from, LocalDate to) {
            return from.isBefore(checkOut) && checkIn.isBefore(to);
        }
    }

    static final class WaitlistEntry {
        final int id;
        final int guestId;
        final RoomType type;
        final LocalDate checkIn;
        final LocalDate checkOut;
        final int guests;

        WaitlistEntry(int id, int guestId, RoomType type, LocalDate checkIn, LocalDate checkOut, int guests) {
            this.id = id;
            this.guestId = guestId;
            this.type = type;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.guests = guests;
        }
    }

    static final class MaintenanceBlock {
        final int roomNumber;
        final LocalDate from;
        final LocalDate to;
        final String reason;

        MaintenanceBlock(int roomNumber, LocalDate from, LocalDate to, String reason) {
            this.roomNumber = roomNumber;
            this.from = from;
            this.to = to;
            this.reason = reason;
        }

        boolean overlaps(LocalDate start, LocalDate end) {
            return start.isBefore(to) && from.isBefore(end);
        }
    }

    static final class HousekeepingTask {
        final int roomNumber;
        final String kind;
        final int priority;
        final int minutes;
        final String assignee;

        HousekeepingTask(int roomNumber, String kind, int priority, int minutes, String assignee) {
            this.roomNumber = roomNumber;
            this.kind = kind;
            this.priority = priority;
            this.minutes = minutes;
            this.assignee = assignee;
        }
    }

    static final class ForecastDay {
        final LocalDate date;
        final int occupancyPercent;
        final double demandMultiplier;
        final long standardPaise;
        final long suitePaise;

        ForecastDay(LocalDate date, int occupancyPercent, double demandMultiplier,
                long standardPaise, long suitePaise) {
            this.date = date;
            this.occupancyPercent = occupancyPercent;
            this.demandMultiplier = demandMultiplier;
            this.standardPaise = standardPaise;
            this.suitePaise = suitePaise;
        }
    }

    static final class Quote {
        final long roomPaise;
        final long servicesPaise;
        final long taxPaise;
        final long totalPaise;
        final List<Long> nightlyPaise;
        long baseRoomPaise;
        long discountPaise;
        long commissionPaise;
        final List<String> factors = new ArrayList<>();

        Quote(long roomPaise, long servicesPaise, List<Long> nightlyPaise) {
            this.roomPaise = roomPaise;
            this.servicesPaise = servicesPaise;
            this.taxPaise = Math.round((roomPaise + servicesPaise) * TAX_PERCENT / 100.0);
            this.totalPaise = roomPaise + servicesPaise + taxPaise;
            this.nightlyPaise = nightlyPaise;
            this.baseRoomPaise = roomPaise;
            this.discountPaise = 0L;
            this.commissionPaise = 0L;
        }

        long netRoomPaise() {
            return roomPaise - commissionPaise;
        }
    }

    interface HotelRepository {
        void save(Hotel hotel) throws IOException;

        boolean load(Hotel hotel) throws IOException;
    }

    static final class CsvHotelRepository implements HotelRepository {
        private final Path file;

        CsvHotelRepository(Path file) {
            this.file = file;
        }

        public void save(Hotel hotel) throws IOException {
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write("VERSION|2");
                writer.newLine();
                for (Guest guest : hotel.guests.values()) {
                    writer.write("GUEST|" + guest.id + "|" + clean(guest.name) + "|"
                            + clean(guest.email) + "|" + clean(guest.phone) + "|"
                            + guest.loyaltyPoints + "|" + guest.lifetimeNights + "|"
                            + guest.completedStays);
                    writer.newLine();
                }
                for (Reservation res : hotel.reservations.values()) {
                    StringBuilder svc = new StringBuilder();
                    for (ServiceType service : res.services) {
                        if (svc.length() > 0) {
                            svc.append('+');
                        }
                        svc.append(service.name());
                    }
                    writer.write("RES|" + res.id + "|" + res.guestId + "|" + res.roomNumber + "|"
                            + res.checkIn + "|" + res.checkOut + "|" + res.guests + "|"
                            + res.status.name() + "|" + svc + "|" + res.paidPaise + "|"
                            + res.cancellationFeePaise + "|" + res.channel.name() + "|"
                            + res.groupId + "|" + res.floorPreference + "|" + res.lockedRoomPaise
                            + "|" + res.pointsRedeemed + "|" + res.pointsEarned + "|"
                            + res.bookedOn + "|" + clean(res.priceExplanation));
                    writer.newLine();
                }
                for (MaintenanceBlock block : hotel.maintenance) {
                    writer.write("MAINT|" + block.roomNumber + "|" + block.from + "|" + block.to
                            + "|" + clean(block.reason));
                    writer.newLine();
                }
                for (WaitlistEntry entry : hotel.waitlist) {
                    writer.write("WAIT|" + entry.id + "|" + entry.guestId + "|" + entry.type.name()
                            + "|" + entry.checkIn + "|" + entry.checkOut + "|" + entry.guests);
                    writer.newLine();
                }
                writer.write("SEQ|" + hotel.nextGuestId + "|" + hotel.nextReservationId + "|"
                        + hotel.nextWaitlistId + "|" + hotel.nextGroupId);
                writer.newLine();
            }
        }

        public boolean load(Hotel hotel) throws IOException {
            if (!Files.exists(file)) {
                return false;
            }
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line = reader.readLine();
                while (line != null) {
                    String[] parts = line.split("\\|", -1);
                    if (parts.length >= 5 && parts[0].equals("GUEST")) {
                        int id = Integer.parseInt(parts[1]);
                        Guest guest = new Guest(id, parts[2], parts[3], parts[4]);
                        if (parts.length >= 8) {
                            guest.loyaltyPoints = Integer.parseInt(parts[5]);
                            guest.lifetimeNights = Integer.parseInt(parts[6]);
                            guest.completedStays = Integer.parseInt(parts[7]);
                        }
                        hotel.guests.put(id, guest);
                    } else if (parts.length >= 11 && parts[0].equals("RES")) {
                        EnumSet<ServiceType> services = EnumSet.noneOf(ServiceType.class);
                        if (!parts[8].isEmpty()) {
                            for (String name : parts[8].split("\\+")) {
                                services.add(ServiceType.valueOf(name));
                            }
                        }
                        Reservation res = new Reservation(Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                                LocalDate.parse(parts[4]), LocalDate.parse(parts[5]),
                                Integer.parseInt(parts[6]), services);
                        res.status = ReservationStatus.valueOf(parts[7]);
                        res.paidPaise = Long.parseLong(parts[9]);
                        res.cancellationFeePaise = Long.parseLong(parts[10]);
                        if (parts.length >= 19) {
                            res.channel = Channel.valueOf(parts[11]);
                            res.groupId = Integer.parseInt(parts[12]);
                            res.floorPreference = Integer.parseInt(parts[13]);
                            res.lockedRoomPaise = Long.parseLong(parts[14]);
                            res.pointsRedeemed = Integer.parseInt(parts[15]);
                            res.pointsRedeemedPaise = res.pointsRedeemed * 100L;
                            res.pointsEarned = Integer.parseInt(parts[16]);
                            res.bookedOn = LocalDate.parse(parts[17]);
                            res.priceExplanation = parts[18];
                        }
                        hotel.reservations.put(res.id, res);
                    } else if (parts.length >= 7 && parts[0].equals("WAIT")) {
                        hotel.waitlist.add(new WaitlistEntry(Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), RoomType.valueOf(parts[3]),
                                LocalDate.parse(parts[4]), LocalDate.parse(parts[5]),
                                Integer.parseInt(parts[6])));
                    } else if (parts.length >= 5 && parts[0].equals("MAINT")) {
                        hotel.maintenance.add(new MaintenanceBlock(Integer.parseInt(parts[1]),
                                LocalDate.parse(parts[2]), LocalDate.parse(parts[3]), parts[4]));
                    } else if (parts.length >= 4 && parts[0].equals("SEQ")) {
                        hotel.nextGuestId = Integer.parseInt(parts[1]);
                        hotel.nextReservationId = Integer.parseInt(parts[2]);
                        hotel.nextWaitlistId = Integer.parseInt(parts[3]);
                        if (parts.length >= 5) {
                            hotel.nextGroupId = Integer.parseInt(parts[4]);
                        }
                    }
                    line = reader.readLine();
                }
            }
            return true;
        }

        private static String clean(String value) {
            return value.replace('|', ' ').replace('\n', ' ');
        }
    }

    static final class Hotel {
        final Map<Integer, Room> rooms = new LinkedHashMap<>();
        final Map<Integer, Guest> guests = new LinkedHashMap<>();
        final Map<Integer, Reservation> reservations = new LinkedHashMap<>();
        final List<WaitlistEntry> waitlist = new ArrayList<>();
        final List<MaintenanceBlock> maintenance = new ArrayList<>();
        LocalDate today;
        int nextGuestId = 1;
        int nextReservationId = 1001;
        int nextWaitlistId = 1;
        int nextGroupId = 1;

        Hotel(LocalDate today) {
            this.today = today;
        }

        void addRoom(int number, RoomType type, int floor) {
            rooms.put(number, new Room(number, type, floor));
        }

        Guest registerGuest(String name, String email, String phone) {
            for (Guest guest : guests.values()) {
                if (guest.email.equalsIgnoreCase(email)) {
                    return null;
                }
            }
            Guest guest = new Guest(nextGuestId, name, email, phone);
            guests.put(guest.id, guest);
            nextGuestId++;
            return guest;
        }

        List<Guest> searchGuests(String query) {
            String q = query.toLowerCase(Locale.ROOT);
            List<Guest> found = new ArrayList<>();
            for (Guest guest : guests.values()) {
                if (guest.name.toLowerCase(Locale.ROOT).contains(q)
                        || guest.email.toLowerCase(Locale.ROOT).contains(q)
                        || String.valueOf(guest.id).equals(q)) {
                    found.add(guest);
                }
            }
            return found;
        }

        static double seasonMultiplier(LocalDate date) {
            int month = date.getMonthValue();
            if (month == 12 || month == 1) {
                return 1.40;
            }
            if (month == 4 || month == 5 || month == 10 || month == 11) {
                return 1.15;
            }
            return 1.0;
        }

        static double weekendMultiplier(LocalDate date) {
            DayOfWeek day = date.getDayOfWeek();
            return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY ? 1.25 : 1.0;
        }

        static long nightlyPaise(RoomType type, LocalDate date) {
            return Math.round(type.basePaise * seasonMultiplier(date) * weekendMultiplier(date));
        }

        Quote quote(RoomType type, LocalDate checkIn, LocalDate checkOut, int guests,
                EnumSet<ServiceType> services) {
            List<Long> nightly = new ArrayList<>();
            long roomTotal = 0L;
            for (LocalDate date = checkIn; date.isBefore(checkOut); date = date.plusDays(1)) {
                long price = nightlyPaise(type, date);
                nightly.add(price);
                roomTotal += price;
            }
            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            long servicesTotal = 0L;
            for (ServiceType service : services) {
                long amount = service.pricePaise;
                if (service.perNight) {
                    amount *= nights;
                }
                if (service.perGuest) {
                    amount *= guests;
                }
                servicesTotal += amount;
            }
            return new Quote(roomTotal, servicesTotal, nightly);
        }


        static int forecastOccupancyPercent(LocalDate date) {
            int month = date.getMonthValue();
            int base = month == 12 || month == 1 ? 68
                    : month == 4 || month == 5 || month == 10 || month == 11 ? 55 : 42;
            DayOfWeek day = date.getDayOfWeek();
            if (day == DayOfWeek.SATURDAY) {
                base += 16;
            } else if (day == DayOfWeek.SUNDAY || day == DayOfWeek.FRIDAY) {
                base += 10;
            } else if (day == DayOfWeek.MONDAY) {
                base -= 4;
            }
            long noise = Math.floorMod(date.toEpochDay() * 37L, 17L) - 8L;
            long value = base + noise;
            return (int) Math.max(5L, Math.min(96L, value));
        }

        static double demandMultiplier(LocalDate date) {
            int occupancy = forecastOccupancyPercent(date);
            if (occupancy < 40) {
                return 0.95;
            }
            if (occupancy < 55) {
                return 1.0;
            }
            if (occupancy < 70) {
                return 1.10;
            }
            if (occupancy < 85) {
                return 1.20;
            }
            return 1.35;
        }

        double leadMultiplier(LocalDate checkIn) {
            long lead = ChronoUnit.DAYS.between(today, checkIn);
            if (lead >= 30) {
                return 0.92;
            }
            if (lead >= 14) {
                return 0.96;
            }
            if (lead >= 7) {
                return 1.0;
            }
            if (lead >= 3) {
                return 1.05;
            }
            return 1.12;
        }

        static double lengthMultiplier(long nights) {
            if (nights >= 7) {
                return 0.88;
            }
            if (nights >= 5) {
                return 0.92;
            }
            if (nights >= 3) {
                return 0.95;
            }
            return 1.0;
        }

        Quote dynamicQuote(int guestId, RoomType type, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services, Channel channel, int redeemPoints) {
            Quote base = quote(type, checkIn, checkOut, guests, services);
            long nights = Math.max(1L, ChronoUnit.DAYS.between(checkIn, checkOut));
            double lead = leadMultiplier(checkIn);
            double length = lengthMultiplier(nights);
            Guest guest = this.guests.get(guestId);
            LoyaltyTier tier = guest == null ? LoyaltyTier.MEMBER : guest.tier();
            double member = 1.0 - tier.discountPercent / 100.0;
            List<Long> nightly = new ArrayList<>();
            long roomTotal = 0L;
            for (LocalDate date = checkIn; date.isBefore(checkOut); date = date.plusDays(1)) {
                long price = Math.round(nightlyPaise(type, date) * demandMultiplier(date)
                        * lead * length * member);
                nightly.add(price);
                roomTotal += price;
            }
            int usablePoints = 0;
            long redeemPaise = 0L;
            if (guest != null && redeemPoints > 0) {
                long capPaise = Math.round(roomTotal * 0.20);
                usablePoints = Math.min(redeemPoints,
                        Math.min(guest.loyaltyPoints, (int) (capPaise / 100L)));
                redeemPaise = usablePoints * 100L;
            }
            Quote result = new Quote(roomTotal - redeemPaise, base.servicesPaise, nightly);
            result.baseRoomPaise = base.roomPaise;
            result.discountPaise = Math.max(0L, base.roomPaise - result.roomPaise);
            result.commissionPaise = Math.round(result.roomPaise
                    * channel.commissionPercent / 100.0);
            result.factors.add("Season and weekend base " + rupees(base.roomPaise));
            result.factors.add("Demand forecast occupancy "
                    + forecastOccupancyPercent(checkIn) + "% on arrival, demand x"
                    + String.format(Locale.ROOT, "%.2f", demandMultiplier(checkIn)));
            result.factors.add("Booking lead time x"
                    + String.format(Locale.ROOT, "%.2f", lead));
            result.factors.add("Length of stay " + nights + " nights x"
                    + String.format(Locale.ROOT, "%.2f", length));
            result.factors.add("Loyalty " + tier + " x"
                    + String.format(Locale.ROOT, "%.2f", member));
            if (usablePoints > 0) {
                result.factors.add("Redeemed " + usablePoints + " points, minus "
                        + rupees(redeemPaise));
            }
            result.factors.add("Channel " + channel + " commission "
                    + channel.commissionPercent + "% = " + rupees(result.commissionPaise)
                    + ", net room revenue " + rupees(result.netRoomPaise()));
            return result;
        }

        List<ForecastDay> forecast(int days) {
            List<ForecastDay> out = new ArrayList<>();
            for (int i = 0; i < days; i++) {
                LocalDate date = today.plusDays(i);
                double demand = demandMultiplier(date);
                out.add(new ForecastDay(date, forecastOccupancyPercent(date), demand,
                        Math.round(nightlyPaise(RoomType.STANDARD, date) * demand),
                        Math.round(nightlyPaise(RoomType.SUITE, date) * demand)));
            }
            return out;
        }

        long forecastAdrPaise(int days) {
            long weighted = 0L;
            long weight = 0L;
            for (ForecastDay day : forecast(days)) {
                long avg = (day.standardPaise + day.suitePaise) / 2L;
                weighted += avg * day.occupancyPercent;
                weight += day.occupancyPercent;
            }
            return weight == 0 ? 0L : weighted / weight;
        }

        int overbookingAllowance() {
            double expectedAttrition = 0.08 + 0.03;
            return (int) Math.floor(rooms.size() * expectedAttrition);
        }

        double walkRiskPercent(int extraBookings) {
            int totalBookings = rooms.size() + extraBookings;
            double showProbability = 0.89;
            double risk = 0.0;
            for (int arrivals = rooms.size() + 1; arrivals <= totalBookings; arrivals++) {
                risk += binomial(totalBookings, arrivals)
                        * Math.pow(showProbability, arrivals)
                        * Math.pow(1.0 - showProbability, totalBookings - arrivals);
            }
            return risk * 100.0;
        }

        private static double binomial(int n, int k) {
            double result = 1.0;
            for (int i = 1; i <= k; i++) {
                result = result * (n - k + i) / i;
            }
            return result;
        }

        boolean addMaintenance(int roomNumber, LocalDate from, LocalDate to, String reason) {
            if (!rooms.containsKey(roomNumber) || !to.isAfter(from)) {
                return false;
            }
            for (Reservation res : reservations.values()) {
                if (res.roomNumber == roomNumber && res.active() && res.overlaps(from, to)) {
                    return false;
                }
            }
            for (MaintenanceBlock block : maintenance) {
                if (block.roomNumber == roomNumber && block.overlaps(from, to)) {
                    return false;
                }
            }
            maintenance.add(new MaintenanceBlock(roomNumber, from, to, reason));
            return true;
        }

        boolean removeMaintenance(int roomNumber, LocalDate from) {
            return maintenance.removeIf(block -> block.roomNumber == roomNumber
                    && block.from.equals(from));
        }

        int allocationScore(Room room, LocalDate checkIn, LocalDate checkOut,
                int floorPreference, List<Room> alreadyChosen) {
            int score = 0;
            if (floorPreference > 0) {
                score += room.floor == floorPreference ? 40 : -15 * Math.abs(room.floor - floorPreference);
            }
            for (Room chosen : alreadyChosen) {
                if (chosen.floor == room.floor) {
                    score += 25;
                    if (Math.abs(chosen.number - room.number) == 1) {
                        score += 20;
                    }
                }
            }
            for (Reservation res : reservations.values()) {
                if (res.roomNumber != room.number || !res.active()) {
                    continue;
                }
                long gapBefore = ChronoUnit.DAYS.between(res.checkOut, checkIn);
                long gapAfter = ChronoUnit.DAYS.between(checkOut, res.checkIn);
                if (gapBefore == 0 || gapAfter == 0) {
                    score += 18;
                } else if (gapBefore == 1 || gapAfter == 1) {
                    score -= 22;
                }
            }
            return score;
        }

        Room allocateRoom(RoomType type, LocalDate checkIn, LocalDate checkOut, int guests,
                int floorPreference, List<Room> alreadyChosen) {
            Room best = null;
            int bestScore = Integer.MIN_VALUE;
            for (Room room : availableRooms(checkIn, checkOut, guests, type, 0L)) {
                boolean taken = false;
                for (Room chosen : alreadyChosen) {
                    if (chosen.number == room.number) {
                        taken = true;
                    }
                }
                if (taken) {
                    continue;
                }
                int score = allocationScore(room, checkIn, checkOut, floorPreference, alreadyChosen);
                if (score > bestScore) {
                    bestScore = score;
                    best = room;
                }
            }
            return best;
        }

        List<HousekeepingTask> housekeepingTasks() {
            String[] staff = {"Anita", "Bala", "Chitra", "Deepak"};
            List<HousekeepingTask> tasks = new ArrayList<>();
            int index = 0;
            for (Reservation res : reservations.values()) {
                Room room = rooms.get(res.roomNumber);
                int minutes = room.type == RoomType.SUITE ? 60
                        : room.type == RoomType.FAMILY ? 50
                        : room.type == RoomType.DELUXE ? 40 : 30;
                if (res.status == ReservationStatus.CHECKED_IN && res.checkOut.equals(today)) {
                    tasks.add(new HousekeepingTask(res.roomNumber, "CHECKOUT_CLEAN", 1, minutes,
                            staff[index++ % staff.length]));
                } else if (res.status == ReservationStatus.CHECKED_IN) {
                    tasks.add(new HousekeepingTask(res.roomNumber, "STAYOVER_REFRESH", 3,
                            Math.max(15, minutes / 2), staff[index++ % staff.length]));
                } else if (res.status == ReservationStatus.CONFIRMED
                        && res.checkIn.equals(today)) {
                    tasks.add(new HousekeepingTask(res.roomNumber, "ARRIVAL_PREP", 2, minutes,
                            staff[index++ % staff.length]));
                }
            }
            for (Room room : rooms.values()) {
                if (room.status == RoomStatus.CLEANING) {
                    boolean listed = false;
                    for (HousekeepingTask task : tasks) {
                        if (task.roomNumber == room.number) {
                            listed = true;
                        }
                    }
                    if (!listed) {
                        tasks.add(new HousekeepingTask(room.number, "CHECKOUT_CLEAN", 1, 35,
                                staff[index++ % staff.length]));
                    }
                }
            }
            tasks.sort(Comparator.comparingInt(task -> task.priority));
            return tasks;
        }

        long channelCommissionPaise(Channel channel) {
            long total = 0L;
            for (Reservation res : reservations.values()) {
                if (res.channel == channel && res.status != ReservationStatus.CANCELLED) {
                    total += Math.round(invoice(res).roomPaise * channel.commissionPercent / 100.0);
                }
            }
            return total;
        }

        long channelGrossPaise(Channel channel) {
            long total = 0L;
            for (Reservation res : reservations.values()) {
                if (res.channel == channel && res.status != ReservationStatus.CANCELLED) {
                    total += invoice(res).roomPaise;
                }
            }
            return total;
        }

        boolean roomFree(int roomNumber, LocalDate checkIn, LocalDate checkOut, int excludeId) {
            for (MaintenanceBlock block : maintenance) {
                if (block.roomNumber == roomNumber && block.overlaps(checkIn, checkOut)) {
                    return false;
                }
            }
            for (Reservation res : reservations.values()) {
                if (res.roomNumber == roomNumber && res.active() && res.id != excludeId
                        && res.overlaps(checkIn, checkOut)) {
                    return false;
                }
            }
            return true;
        }

        List<Room> availableRooms(LocalDate checkIn, LocalDate checkOut, int guests,
                RoomType type, long maxAvgNightlyPaise) {
            List<Room> found = new ArrayList<>();
            long nights = Math.max(1L, ChronoUnit.DAYS.between(checkIn, checkOut));
            for (Room room : rooms.values()) {
                if (room.status == RoomStatus.MAINTENANCE) {
                    continue;
                }
                if (type != null && room.type != type) {
                    continue;
                }
                if (room.type.capacity < guests) {
                    continue;
                }
                if (!roomFree(room.number, checkIn, checkOut, -1)) {
                    continue;
                }
                Quote quote = quote(room.type, checkIn, checkOut, guests,
                        EnumSet.noneOf(ServiceType.class));
                if (maxAvgNightlyPaise > 0 && quote.roomPaise / nights > maxAvgNightlyPaise) {
                    continue;
                }
                found.add(room);
            }
            found.sort(Comparator.comparingLong(room -> room.type.basePaise));
            return found;
        }

        Reservation book(int guestId, int roomNumber, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services) {
            return book(guestId, roomNumber, checkIn, checkOut, guests, services,
                    Channel.DIRECT, 0, 0, 0);
        }

        Reservation book(int guestId, int roomNumber, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services, Channel channel,
                int floorPreference, int redeemPoints, int groupId) {
            Room room = rooms.get(roomNumber);
            if (room == null || !guestsMapHas(guestId) || !checkOut.isAfter(checkIn)
                    || guests < 1 || guests > room.type.capacity
                    || room.status == RoomStatus.MAINTENANCE
                    || !roomFree(roomNumber, checkIn, checkOut, -1)) {
                return null;
            }
            Quote quote = dynamicQuote(guestId, room.type, checkIn, checkOut, guests, services,
                    channel, redeemPoints);
            Reservation res = new Reservation(nextReservationId, guestId, roomNumber, checkIn,
                    checkOut, guests, services);
            res.channel = channel;
            res.floorPreference = floorPreference;
            res.groupId = groupId;
            res.lockedRoomPaise = quote.roomPaise;
            res.bookedOn = today;
            res.priceExplanation = String.join("; ", quote.factors);
            Guest guest = this.guests.get(guestId);
            int capPoints = (int) (Math.round((quote.roomPaise + redeemPoints * 100L) * 0.20)
                    / 100L);
            res.pointsRedeemed = Math.max(0, Math.min(redeemPoints,
                    Math.min(guest.loyaltyPoints, capPoints)));
            res.pointsRedeemedPaise = res.pointsRedeemed * 100L;
            guest.loyaltyPoints -= res.pointsRedeemed;
            reservations.put(res.id, res);
            nextReservationId++;
            return res;
        }

        List<Reservation> bookGroup(int guestId, RoomType type, int roomCount,
                LocalDate checkIn, LocalDate checkOut, int guestsPerRoom,
                EnumSet<ServiceType> services, Channel channel, int floorPreference) {
            List<Room> chosen = new ArrayList<>();
            for (int i = 0; i < roomCount; i++) {
                Room room = allocateRoom(type, checkIn, checkOut, guestsPerRoom,
                        floorPreference, chosen);
                if (room == null) {
                    return new ArrayList<>();
                }
                chosen.add(room);
            }
            int groupId = nextGroupId++;
            List<Reservation> booked = new ArrayList<>();
            for (Room room : chosen) {
                Reservation res = book(guestId, room.number, checkIn, checkOut, guestsPerRoom,
                        services, channel, floorPreference, 0, groupId);
                if (res != null) {
                    booked.add(res);
                }
            }
            return booked;
        }

        private boolean guestsMapHas(int guestId) {
            return guests.containsKey(guestId);
        }

        Reservation bookAny(int guestId, RoomType type, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services) {
            return bookAny(guestId, type, checkIn, checkOut, guests, services,
                    Channel.DIRECT, 0, 0);
        }

        Reservation bookAny(int guestId, RoomType type, LocalDate checkIn, LocalDate checkOut,
                int guests, EnumSet<ServiceType> services, Channel channel,
                int floorPreference, int redeemPoints) {
            Room room = allocateRoom(type, checkIn, checkOut, guests, floorPreference,
                    new ArrayList<>());
            if (room == null) {
                return null;
            }
            return book(guestId, room.number, checkIn, checkOut, guests, services, channel,
                    floorPreference, redeemPoints, 0);
        }

        WaitlistEntry joinWaitlist(int guestId, RoomType type, LocalDate checkIn,
                LocalDate checkOut, int guests) {
            WaitlistEntry entry = new WaitlistEntry(nextWaitlistId, guestId, type, checkIn,
                    checkOut, guests);
            waitlist.add(entry);
            nextWaitlistId++;
            return entry;
        }

        List<Reservation> promoteWaitlist() {
            List<Reservation> promoted = new ArrayList<>();
            List<WaitlistEntry> remaining = new ArrayList<>();
            for (WaitlistEntry entry : waitlist) {
                Reservation res = bookAny(entry.guestId, entry.type, entry.checkIn, entry.checkOut,
                        entry.guests, EnumSet.noneOf(ServiceType.class));
                if (res == null) {
                    remaining.add(entry);
                } else {
                    promoted.add(res);
                }
            }
            waitlist.clear();
            waitlist.addAll(remaining);
            return promoted;
        }

        boolean modify(int reservationId, int newRoomNumber, LocalDate newIn, LocalDate newOut) {
            Reservation res = reservations.get(reservationId);
            Room room = rooms.get(newRoomNumber);
            if (res == null || room == null || res.status != ReservationStatus.CONFIRMED
                    || !newOut.isAfter(newIn) || res.guests > room.type.capacity
                    || room.status == RoomStatus.MAINTENANCE
                    || !roomFree(newRoomNumber, newIn, newOut, reservationId)) {
                return false;
            }
            res.roomNumber = newRoomNumber;
            res.checkIn = newIn;
            res.checkOut = newOut;
            Quote quote = dynamicQuote(res.guestId, room.type, newIn, newOut, res.guests,
                    res.services, res.channel, 0);
            res.lockedRoomPaise = quote.roomPaise;
            res.priceExplanation = String.join("; ", quote.factors);
            return true;
        }

        static int cancellationPercent(long daysBefore) {
            if (daysBefore >= 7) {
                return 0;
            }
            if (daysBefore >= 3) {
                return 25;
            }
            if (daysBefore >= 1) {
                return 50;
            }
            return 100;
        }

        long cancellationFee(Reservation res) {
            long daysBefore = ChronoUnit.DAYS.between(today, res.checkIn);
            Quote quote = invoice(res);
            if (daysBefore <= 0) {
                return Math.round(quote.roomPaise / (double) Math.max(1L, res.nights()));
            }
            return Math.round(quote.roomPaise * cancellationPercent(daysBefore) / 100.0);
        }

        long cancel(int reservationId) {
            Reservation res = reservations.get(reservationId);
            if (res == null || res.status != ReservationStatus.CONFIRMED) {
                return -1L;
            }
            long fee = cancellationFee(res);
            res.cancellationFeePaise = fee;
            res.status = ReservationStatus.CANCELLED;
            return fee;
        }

        boolean checkIn(int reservationId) {
            Reservation res = reservations.get(reservationId);
            if (res == null || res.status != ReservationStatus.CONFIRMED
                    || today.isBefore(res.checkIn) || !today.isBefore(res.checkOut)) {
                return false;
            }
            res.status = ReservationStatus.CHECKED_IN;
            rooms.get(res.roomNumber).status = RoomStatus.OCCUPIED;
            return true;
        }

        boolean checkOut(int reservationId) {
            Reservation res = reservations.get(reservationId);
            if (res == null || res.status != ReservationStatus.CHECKED_IN) {
                return false;
            }
            res.status = ReservationStatus.COMPLETED;
            rooms.get(res.roomNumber).status = RoomStatus.CLEANING;
            Guest guest = guests.get(res.guestId);
            if (guest != null && res.pointsEarned == 0) {
                res.pointsEarned = (int) (invoice(res).roomPaise / 10000L);
                guest.loyaltyPoints += res.pointsEarned;
                guest.lifetimeNights += (int) res.nights();
                guest.completedStays++;
            }
            return true;
        }

        Quote invoice(Reservation res) {
            Room room = rooms.get(res.roomNumber);
            Quote base = quote(room.type, res.checkIn, res.checkOut, res.guests, res.services);
            if (res.lockedRoomPaise <= 0) {
                return base;
            }
            long nights = Math.max(1L, res.nights());
            List<Long> nightly = new ArrayList<>();
            long each = res.lockedRoomPaise / nights;
            for (long i = 0; i < nights; i++) {
                nightly.add(i == nights - 1 ? res.lockedRoomPaise - each * (nights - 1) : each);
            }
            Quote locked = new Quote(res.lockedRoomPaise, base.servicesPaise, nightly);
            locked.baseRoomPaise = base.roomPaise;
            locked.discountPaise = Math.max(0L, base.roomPaise - res.lockedRoomPaise);
            locked.commissionPaise = Math.round(res.lockedRoomPaise
                    * res.channel.commissionPercent / 100.0);
            if (!res.priceExplanation.isEmpty()) {
                locked.factors.add(res.priceExplanation);
            }
            return locked;
        }

        long balance(Reservation res) {
            if (res.status == ReservationStatus.CANCELLED) {
                return Math.max(0L, res.cancellationFeePaise - res.paidPaise);
            }
            return Math.max(0L, invoice(res).totalPaise - res.paidPaise);
        }

        boolean pay(int reservationId, long amountPaise) {
            Reservation res = reservations.get(reservationId);
            if (res == null || amountPaise <= 0 || res.status == ReservationStatus.CANCELLED
                    || amountPaise > balance(res)) {
                return false;
            }
            res.paidPaise += amountPaise;
            return true;
        }

        long roomNightsSold(LocalDate from, LocalDate to) {
            long sold = 0L;
            for (Reservation res : reservations.values()) {
                if (res.status == ReservationStatus.CANCELLED
                        || res.status == ReservationStatus.NO_SHOW) {
                    continue;
                }
                LocalDate start = res.checkIn.isAfter(from) ? res.checkIn : from;
                LocalDate end = res.checkOut.isBefore(to) ? res.checkOut : to;
                if (start.isBefore(end)) {
                    sold += ChronoUnit.DAYS.between(start, end);
                }
            }
            return sold;
        }

        long roomRevenuePaise(LocalDate from, LocalDate to) {
            long revenue = 0L;
            for (Reservation res : reservations.values()) {
                if (res.status == ReservationStatus.CANCELLED
                        || res.status == ReservationStatus.NO_SHOW) {
                    continue;
                }
                LocalDate start = res.checkIn.isAfter(from) ? res.checkIn : from;
                LocalDate end = res.checkOut.isBefore(to) ? res.checkOut : to;
                if (start.isBefore(end)) {
                    long overlapNights = ChronoUnit.DAYS.between(start, end);
                    revenue += Math.round(invoice(res).roomPaise * overlapNights
                            / (double) Math.max(1L, res.nights()));
                }
            }
            return revenue;
        }

        void seedRooms() {
            addRoom(101, RoomType.STANDARD, 1);
            addRoom(102, RoomType.STANDARD, 1);
            addRoom(103, RoomType.STANDARD, 1);
            addRoom(104, RoomType.STANDARD, 1);
            addRoom(201, RoomType.DELUXE, 2);
            addRoom(202, RoomType.DELUXE, 2);
            addRoom(203, RoomType.DELUXE, 2);
            addRoom(204, RoomType.FAMILY, 2);
            addRoom(301, RoomType.SUITE, 3);
            addRoom(302, RoomType.SUITE, 3);
            addRoom(303, RoomType.FAMILY, 3);
            addRoom(304, RoomType.DELUXE, 3);
        }

        void seedSampleData() {
            Guest asha = registerGuest("Asha Verma", "asha@example.com", "9810000001");
            Guest rohan = registerGuest("Rohan Mehta", "rohan@example.com", "9810000002");
            Guest meera = registerGuest("Meera Nair", "meera@example.com", "9810000003");
            Guest karan = registerGuest("Karan Singh", "karan@example.com", "9810000004");
            asha.loyaltyPoints = 2400;
            asha.lifetimeNights = 18;
            asha.completedStays = 6;
            rohan.loyaltyPoints = 650;
            rohan.lifetimeNights = 5;
            rohan.completedStays = 2;
            meera.loyaltyPoints = 5200;
            meera.lifetimeNights = 34;
            meera.completedStays = 11;
            karan.loyaltyPoints = 180;
            Reservation first = book(asha.id, 201, today, today.plusDays(3), 2,
                    EnumSet.of(ServiceType.BREAKFAST));
            if (first != null) {
                pay(first.id, invoice(first).totalPaise / 2);
                checkIn(first.id);
            }
            book(rohan.id, 301, today.plusDays(2), today.plusDays(5), 2,
                    EnumSet.of(ServiceType.BREAKFAST, ServiceType.SPA), Channel.OTA, 3, 0, 0);
            book(meera.id, 204, today.plusDays(1), today.plusDays(4), 4,
                    EnumSet.of(ServiceType.BREAKFAST, ServiceType.AIRPORT_TRANSFER),
                    Channel.CORPORATE, 2, 500, 0);
            book(karan.id, 101, today.plusDays(4), today.plusDays(6), 1,
                    EnumSet.noneOf(ServiceType.class), Channel.WALK_IN, 1, 0, 0);
            Reservation past = book(asha.id, 102, today.minusDays(6), today.minusDays(4), 2,
                    EnumSet.noneOf(ServiceType.class));
            if (past != null) {
                past.status = ReservationStatus.COMPLETED;
            }
            addMaintenance(103, today.plusDays(7), today.plusDays(10),
                    "Bathroom plumbing repair");
        }
    }

    static String rupees(long paise) {
        long abs = Math.abs(paise);
        return (paise < 0 ? "-" : "") + "Rs " + (abs / 100) + "."
                + String.format(Locale.ROOT, "%02d", abs % 100);
    }

    static final class InputClosed extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private final Scanner scanner;
    private final Hotel hotel;
    private final HotelRepository repository;

    P10_Hotel_Booking_System(Scanner scanner, Hotel hotel, HotelRepository repository) {
        this.scanner = scanner;
        this.hotel = hotel;
        this.repository = repository;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new InputClosed();
        }
        return scanner.nextLine().trim();
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                System.out.println("Please enter a whole number.");
                continue;
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private long readRupeesPaise(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                double value = Double.parseDouble(text);
                if (value > 0) {
                    return Math.round(value * 100.0);
                }
            } catch (NumberFormatException ignored) {
                System.out.println("Please enter an amount like 1500 or 1500.50.");
                continue;
            }
            System.out.println("Amount must be greater than zero.");
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String text = readLine(prompt + " (yyyy-MM-dd): ");
            try {
                return LocalDate.parse(text, DATE_FMT);
            } catch (DateTimeParseException ignored) {
                System.out.println("Please enter a valid date like 2026-12-20.");
            }
        }
    }

    private RoomType readRoomType(boolean allowAny) {
        System.out.println("Room types: 1 Standard, 2 Deluxe, 3 Suite, 4 Family"
                + (allowAny ? ", 0 Any" : ""));
        int choice = readInt("Choose type: ", allowAny ? 0 : 1, 4);
        if (choice == 0) {
            return null;
        }
        return RoomType.values()[choice - 1];
    }

    private EnumSet<ServiceType> readServices() {
        EnumSet<ServiceType> services = EnumSet.noneOf(ServiceType.class);
        System.out.println("Extra services, enter numbers separated by spaces, or blank for none:");
        ServiceType[] all = ServiceType.values();
        for (int i = 0; i < all.length; i++) {
            System.out.println((i + 1) + " " + all[i] + " " + rupees(all[i].pricePaise)
                    + (all[i].perNight ? " per night" : " flat")
                    + (all[i].perGuest ? " per guest" : ""));
        }
        String text = readLine("Services: ");
        if (text.isEmpty()) {
            return services;
        }
        for (String token : text.split("\\s+")) {
            try {
                int index = Integer.parseInt(token) - 1;
                if (index >= 0 && index < all.length) {
                    services.add(all[index]);
                } else {
                    System.out.println("Ignored unknown service number: " + token);
                }
            } catch (NumberFormatException ignored) {
                System.out.println("Ignored invalid service entry: " + token);
            }
        }
        return services;
    }

    private void saveQuietly() {
        try {
            repository.save(hotel);
        } catch (IOException e) {
            System.out.println("Could not save data file: " + e.getMessage());
        }
    }

    private void printQuote(Quote quote, LocalDate checkIn) {
        LocalDate date = checkIn;
        for (Long nightly : quote.nightlyPaise) {
            System.out.println("  " + date + " " + date.getDayOfWeek() + " " + rupees(nightly));
            date = date.plusDays(1);
        }
        for (String factor : quote.factors) {
            System.out.println("  Factor: " + factor);
        }
        System.out.println("Room total: " + rupees(quote.roomPaise));
        System.out.println("Services total: " + rupees(quote.servicesPaise));
        System.out.println("GST (12%): " + rupees(quote.taxPaise));
        System.out.println("Grand total: " + rupees(quote.totalPaise));
    }

    private void printReservation(Reservation res) {
        Guest guest = hotel.guests.get(res.guestId);
        Room room = hotel.rooms.get(res.roomNumber);
        Quote quote = hotel.invoice(res);
        System.out.println("Reservation " + res.id + " | " + (guest == null ? "?" : guest.name)
                + " | Room " + res.roomNumber + " " + room.type + " | " + res.checkIn
                + " to " + res.checkOut + " (" + res.nights() + " nights, checkout day free)"
                + " | Guests " + res.guests + " | " + res.status);
        System.out.println("  Services: " + (res.services.isEmpty() ? "none" : res.services)
                + " | Total " + rupees(quote.totalPaise) + " | Paid " + rupees(res.paidPaise)
                + " | Balance " + rupees(hotel.balance(res))
                + (res.status == ReservationStatus.CANCELLED
                        ? " | Cancellation fee " + rupees(res.cancellationFeePaise) : ""));
        System.out.println("  Channel " + res.channel + " | Commission "
                + rupees(quote.commissionPaise) + " | Net room " + rupees(quote.netRoomPaise())
                + (res.groupId > 0 ? " | Group " + res.groupId : "")
                + " | Points redeemed " + res.pointsRedeemed + " earned " + res.pointsEarned);
    }

    private void showRooms() {
        for (Room room : hotel.rooms.values()) {
            System.out.println("Room " + room.number + " | " + room.type + " | Floor " + room.floor
                    + " | Sleeps " + room.type.capacity + " | Base " + rupees(room.type.basePaise)
                    + " per night | " + room.status + " | " + room.type.amenities);
        }
        System.out.println("Pricing: weekend nights (Sat, Sun) x1.25, peak season (Dec, Jan) x1.40,"
                + " shoulder (Apr, May, Oct, Nov) x1.15, GST 12%.");
    }

    private void searchAvailable() {
        LocalDate checkIn = readDate("Check-in date");
        LocalDate checkOut = readDate("Check-out date");
        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        int guests = readInt("Guests: ", 1, 10);
        RoomType type = readRoomType(true);
        String maxText = readLine("Max average nightly price in Rs, blank for no limit: ");
        long maxPaise = 0L;
        if (!maxText.isEmpty()) {
            try {
                maxPaise = Math.round(Double.parseDouble(maxText) * 100.0);
            } catch (NumberFormatException ignored) {
                System.out.println("Ignoring invalid max price.");
            }
        }
        List<Room> options = hotel.availableRooms(checkIn, checkOut, guests, type, maxPaise);
        if (options.isEmpty()) {
            System.out.println("No rooms available for those dates and filters.");
            return;
        }
        for (Room room : options) {
            Quote quote = hotel.quote(room.type, checkIn, checkOut, guests,
                    EnumSet.noneOf(ServiceType.class));
            System.out.println("Room " + room.number + " " + room.type + " sleeps "
                    + room.type.capacity + " | Room total " + rupees(quote.roomPaise)
                    + " | With GST " + rupees(quote.totalPaise));
        }
    }

    private void registerGuest() {
        String name = readLine("Guest name: ");
        String email = readLine("Guest email: ");
        String phone = readLine("Guest phone: ");
        if (name.isEmpty() || !email.contains("@")) {
            System.out.println("Name and a valid email are required.");
            return;
        }
        Guest guest = hotel.registerGuest(name, email, phone);
        if (guest == null) {
            System.out.println("A guest with that email already exists.");
            return;
        }
        saveQuietly();
        System.out.println("Registered guest " + guest.id + ": " + guest.name);
    }

    private void searchGuests() {
        String query = readLine("Search by name, email, or id: ");
        List<Guest> found = hotel.searchGuests(query);
        if (found.isEmpty()) {
            System.out.println("No guests matched.");
            return;
        }
        for (Guest guest : found) {
            System.out.println(guest.id + " | " + guest.name + " | " + guest.email + " | "
                    + guest.phone + " | " + guest.tier() + " " + guest.loyaltyPoints
                    + " points, " + guest.completedStays + " stays, "
                    + guest.lifetimeNights + " nights");
        }
    }

    private void book() {
        int guestId = readInt("Guest id: ", 1, 1000000);
        if (!hotel.guests.containsKey(guestId)) {
            System.out.println("Guest not found. Register the guest first.");
            return;
        }
        LocalDate checkIn = readDate("Check-in date");
        LocalDate checkOut = readDate("Check-out date");
        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        int guests = readInt("Guests: ", 1, 10);
        RoomType type = readRoomType(false);
        EnumSet<ServiceType> services = readServices();
        Channel channel = readChannel();
        int floorPreference = readInt("Floor preference 0 any, 1 to 3: ", 0, 3);
        Guest guest = hotel.guests.get(guestId);
        System.out.println("Loyalty: " + guest.tier() + ", " + guest.loyaltyPoints
                + " points. 100 points = Rs 100, redemption capped at 20% of room total.");
        int redeem = readInt("Points to redeem, 0 for none: ", 0, 100000);
        Quote quote = hotel.dynamicQuote(guestId, type, checkIn, checkOut, guests, services,
                channel, redeem);
        System.out.println("Dynamic price quote for " + type + ":");
        printQuote(quote, checkIn);
        Reservation res = hotel.bookAny(guestId, type, checkIn, checkOut, guests, services,
                channel, floorPreference, redeem);
        if (res == null) {
            System.out.println("No " + type + " room is free for the full stay.");
            String join = readLine("Join the waitlist? (y/n): ");
            if (join.equalsIgnoreCase("y")) {
                WaitlistEntry entry = hotel.joinWaitlist(guestId, type, checkIn, checkOut, guests);
                saveQuietly();
                System.out.println("Waitlist entry " + entry.id + " created. Position "
                        + hotel.waitlist.size() + ".");
            }
            return;
        }
        saveQuietly();
        System.out.println("Booked successfully:");
        printReservation(res);
    }

    private void modify() {
        int id = readInt("Reservation id: ", 1, 1000000);
        Reservation res = hotel.reservations.get(id);
        if (res == null) {
            System.out.println("Reservation not found.");
            return;
        }
        printReservation(res);
        int roomNumber = readInt("New room number (same room is allowed): ", 1, 100000);
        LocalDate checkIn = readDate("New check-in date");
        LocalDate checkOut = readDate("New check-out date");
        if (hotel.modify(id, roomNumber, checkIn, checkOut)) {
            saveQuietly();
            System.out.println("Reservation modified:");
            printReservation(res);
        } else {
            System.out.println("Modification rejected: room unavailable, capacity exceeded,"
                    + " or reservation is not in CONFIRMED state.");
        }
    }

    private void cancel() {
        int id = readInt("Reservation id: ", 1, 1000000);
        Reservation res = hotel.reservations.get(id);
        if (res == null) {
            System.out.println("Reservation not found.");
            return;
        }
        long daysBefore = ChronoUnit.DAYS.between(hotel.today, res.checkIn);
        System.out.println("Cancellation policy: 7+ days before check-in free, 3 to 6 days 25%"
                + " of room total, 1 to 2 days 50%, same day or later first night.");
        System.out.println("Days before check-in: " + daysBefore + " | Fee if cancelled now: "
                + rupees(hotel.cancellationFee(res)));
        String confirm = readLine("Confirm cancellation? (y/n): ");
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("Cancellation aborted.");
            return;
        }
        long fee = hotel.cancel(id);
        if (fee < 0) {
            System.out.println("Only CONFIRMED reservations can be cancelled.");
            return;
        }
        long refund = Math.max(0L, res.paidPaise - fee);
        System.out.println("Cancelled. Fee " + rupees(fee) + " | Refund due " + rupees(refund)
                + " | Balance due " + rupees(hotel.balance(res)));
        List<Reservation> promoted = hotel.promoteWaitlist();
        for (Reservation promotedRes : promoted) {
            System.out.println("Waitlist promoted:");
            printReservation(promotedRes);
        }
        saveQuietly();
    }

    private void checkInOut(boolean isCheckIn) {
        int id = readInt("Reservation id: ", 1, 1000000);
        boolean ok = isCheckIn ? hotel.checkIn(id) : hotel.checkOut(id);
        if (!ok) {
            System.out.println(isCheckIn
                    ? "Check-in rejected: reservation must be CONFIRMED and today (" + hotel.today
                            + ") must fall inside the stay."
                    : "Check-out rejected: reservation is not CHECKED_IN.");
            return;
        }
        saveQuietly();
        Reservation res = hotel.reservations.get(id);
        System.out.println(isCheckIn ? "Checked in. Room is now OCCUPIED."
                : "Checked out. Room sent to housekeeping (CLEANING).");
        printReservation(res);
    }

    private void housekeeping() {
        for (Room room : hotel.rooms.values()) {
            System.out.println("Room " + room.number + " " + room.type + " | " + room.status);
        }
        int number = readInt("Room number to update, 0 to go back: ", 0, 100000);
        if (number == 0) {
            return;
        }
        Room room = hotel.rooms.get(number);
        if (room == null) {
            System.out.println("Room not found.");
            return;
        }
        System.out.println("Set status: 1 AVAILABLE (clean), 2 CLEANING, 3 MAINTENANCE");
        int choice = readInt("Choose: ", 1, 3);
        room.status = choice == 1 ? RoomStatus.AVAILABLE
                : choice == 2 ? RoomStatus.CLEANING : RoomStatus.MAINTENANCE;
        System.out.println("Room " + number + " is now " + room.status + ".");
    }

    private void pay() {
        int id = readInt("Reservation id: ", 1, 1000000);
        Reservation res = hotel.reservations.get(id);
        if (res == null) {
            System.out.println("Reservation not found.");
            return;
        }
        printReservation(res);
        long amount = readRupeesPaise("Payment amount in Rs: ");
        if (hotel.pay(id, amount)) {
            saveQuietly();
            System.out.println("Payment recorded. Balance now " + rupees(hotel.balance(res)) + ".");
        } else {
            System.out.println("Payment rejected: amount exceeds balance or reservation is cancelled.");
        }
    }

    private void invoice() {
        int id = readInt("Reservation id: ", 1, 1000000);
        Reservation res = hotel.reservations.get(id);
        if (res == null) {
            System.out.println("Reservation not found.");
            return;
        }
        Guest guest = hotel.guests.get(res.guestId);
        System.out.println("Invoice for reservation " + res.id + " | "
                + (guest == null ? "?" : guest.name) + " | Room " + res.roomNumber);
        printQuote(hotel.invoice(res), res.checkIn);
        System.out.println("Paid: " + rupees(res.paidPaise) + " | Balance: "
                + rupees(hotel.balance(res)));
    }

    private void listReservations() {
        if (hotel.reservations.isEmpty()) {
            System.out.println("No reservations yet.");
            return;
        }
        for (Reservation res : hotel.reservations.values()) {
            printReservation(res);
        }
        if (!hotel.waitlist.isEmpty()) {
            System.out.println("Waitlist:");
            for (WaitlistEntry entry : hotel.waitlist) {
                System.out.println("  Entry " + entry.id + " | Guest " + entry.guestId + " | "
                        + entry.type + " | " + entry.checkIn + " to " + entry.checkOut
                        + " | Guests " + entry.guests);
            }
        }
    }

    private void reports() {
        LocalDate from = readDate("Report from date");
        LocalDate to = readDate("Report to date (exclusive)");
        if (!to.isAfter(from)) {
            System.out.println("Report end must be after start.");
            return;
        }
        long days = ChronoUnit.DAYS.between(from, to);
        long available = (long) hotel.rooms.size() * days;
        long sold = hotel.roomNightsSold(from, to);
        long revenue = hotel.roomRevenuePaise(from, to);
        double occupancy = available == 0 ? 0.0 : sold * 100.0 / available;
        long adr = sold == 0 ? 0L : Math.round(revenue / (double) sold);
        long revpar = available == 0 ? 0L : Math.round(revenue / (double) available);
        System.out.println("Period " + from + " to " + to + " (" + days + " days, "
                + hotel.rooms.size() + " rooms)");
        System.out.println("Room nights sold: " + sold + " of " + available);
        System.out.println(String.format(Locale.ROOT, "Occupancy: %.2f%%", occupancy));
        System.out.println("Room revenue: " + rupees(revenue));
        System.out.println("ADR (average daily rate): " + rupees(adr));
        System.out.println("RevPAR (revenue per available room): " + rupees(revpar));
        long collected = 0L;
        long fees = 0L;
        for (Reservation res : hotel.reservations.values()) {
            collected += res.paidPaise;
            fees += res.cancellationFeePaise;
        }
        System.out.println("Payments collected (all time): " + rupees(collected)
                + " | Cancellation fees charged: " + rupees(fees));
    }


    private Channel readChannel() {
        System.out.println("Booking channel: 1 Direct (0% commission), 2 OTA (18%),"
                + " 3 Walk-in (0%), 4 Corporate (10%)");
        int choice = readInt("Choose channel: ", 1, 4);
        return Channel.values()[choice - 1];
    }

    private void dynamicQuote() {
        int guestId = readInt("Guest id, 0 for no member pricing: ", 0, 1000000);
        LocalDate checkIn = readDate("Check-in date");
        LocalDate checkOut = readDate("Check-out date");
        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        int guests = readInt("Guests: ", 1, 10);
        RoomType type = readRoomType(false);
        Channel channel = readChannel();
        Quote quote = hotel.dynamicQuote(guestId, type, checkIn, checkOut, guests,
                EnumSet.noneOf(ServiceType.class), channel, 0);
        System.out.println("Dynamic pricing explanation:");
        printQuote(quote, checkIn);
        System.out.println("Forecast occupancy on arrival: "
                + Hotel.forecastOccupancyPercent(checkIn) + "%");
    }

    private void revenueForecast() {
        System.out.println("Revenue forecast, next 30 days (seeded deterministic demand model;"
                + " simulated, not a live channel feed):");
        for (ForecastDay day : hotel.forecast(30)) {
            System.out.println(day.date + " " + day.date.getDayOfWeek()
                    + " | Forecast occupancy " + day.occupancyPercent + "%"
                    + " | Demand x" + String.format(Locale.ROOT, "%.2f", day.demandMultiplier)
                    + " | Recommended Standard " + rupees(day.standardPaise)
                    + " | Suite " + rupees(day.suitePaise));
        }
        long adr = hotel.forecastAdrPaise(30);
        double avgOcc = 0.0;
        for (ForecastDay day : hotel.forecast(30)) {
            avgOcc += day.occupancyPercent;
        }
        avgOcc /= 30.0;
        System.out.println(String.format(Locale.ROOT,
                "Forecast average occupancy %.1f%% | Forecast ADR %s | Forecast RevPAR %s",
                avgOcc, rupees(adr), rupees(Math.round(adr * avgOcc / 100.0))));
        int allowance = hotel.overbookingAllowance();
        System.out.println("Overbooking allowance: " + allowance + " room(s) based on 8%"
                + " cancellation and 3% no-show assumptions.");
        for (int extra = 0; extra <= allowance + 1; extra++) {
            System.out.println(String.format(Locale.ROOT,
                    "  Overbook by %d: walk risk %.2f%%", extra,
                    hotel.walkRiskPercent(extra)));
        }
    }

    private void groupBooking() {
        int guestId = readInt("Guest id: ", 1, 1000000);
        if (!hotel.guests.containsKey(guestId)) {
            System.out.println("Guest not found.");
            return;
        }
        LocalDate checkIn = readDate("Check-in date");
        LocalDate checkOut = readDate("Check-out date");
        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        RoomType type = readRoomType(false);
        int roomCount = readInt("Rooms needed: ", 1, 12);
        int guestsPerRoom = readInt("Guests per room: ", 1, 10);
        Channel channel = readChannel();
        int floorPreference = readInt("Floor preference 0 any, 1 to 3: ", 0, 3);
        List<Reservation> booked = hotel.bookGroup(guestId, type, roomCount, checkIn, checkOut,
                guestsPerRoom, EnumSet.noneOf(ServiceType.class), channel, floorPreference);
        if (booked.isEmpty()) {
            System.out.println("Group booking failed: not enough adjacent suitable rooms."
                    + " Nothing was booked.");
            return;
        }
        saveQuietly();
        System.out.println("Group booking " + booked.get(0).groupId + " confirmed, smart"
                + " allocation chose same-floor adjacent rooms where possible:");
        for (Reservation res : booked) {
            printReservation(res);
        }
    }

    private void loyalty() {
        int guestId = readInt("Guest id: ", 1, 1000000);
        Guest guest = hotel.guests.get(guestId);
        if (guest == null) {
            System.out.println("Guest not found.");
            return;
        }
        System.out.println(guest.name + " | Tier " + guest.tier() + " | Points "
                + guest.loyaltyPoints + " | Member discount " + guest.tier().discountPercent
                + "% | Completed stays " + guest.completedStays + " | Lifetime nights "
                + guest.lifetimeNights);
        System.out.println("Tiers: Silver 500 points 3% off, Gold 2000 points 7% off,"
                + " Platinum 5000 points 12% off. Earn 1 point per Rs 100 of room spend"
                + " at checkout. Redeem 100 points for Rs 100, capped at 20% of room total.");
        for (LoyaltyTier tier : LoyaltyTier.values()) {
            if (guest.loyaltyPoints < tier.minPoints) {
                System.out.println("Next tier " + tier + " needs "
                        + (tier.minPoints - guest.loyaltyPoints) + " more points.");
                break;
            }
        }
        System.out.println("Stay history:");
        boolean any = false;
        for (Reservation res : hotel.reservations.values()) {
            if (res.guestId == guestId) {
                printReservation(res);
                any = true;
            }
        }
        if (!any) {
            System.out.println("No stays yet.");
        }
    }

    private void housekeepingBoard() {
        System.out.println("Room status board:");
        for (Room room : hotel.rooms.values()) {
            String tonight = hotel.roomFree(room.number, hotel.today, hotel.today.plusDays(1), -1)
                    ? "free tonight" : "booked or blocked tonight";
            System.out.println("Room " + room.number + " " + room.type + " floor " + room.floor
                    + " | " + room.status + " | " + tonight);
        }
        System.out.println("Housekeeping tasks for today, priority order:");
        List<HousekeepingTask> tasks = hotel.housekeepingTasks();
        if (tasks.isEmpty()) {
            System.out.println("No tasks today.");
        }
        int totalMinutes = 0;
        for (HousekeepingTask task : tasks) {
            totalMinutes += task.minutes;
            System.out.println("P" + task.priority + " Room " + task.roomNumber + " "
                    + task.kind + " | " + task.minutes + " min | Assigned " + task.assignee);
        }
        System.out.println("Total housekeeping load: " + totalMinutes + " minutes across "
                + tasks.size() + " tasks.");
    }

    private void maintenance() {
        System.out.println("Maintenance blocks:");
        if (hotel.maintenance.isEmpty()) {
            System.out.println("None.");
        }
        for (MaintenanceBlock block : hotel.maintenance) {
            System.out.println("Room " + block.roomNumber + " | " + block.from + " to "
                    + block.to + " | " + block.reason);
        }
        int action = readInt("1 Add block, 2 Remove block, 0 Back: ", 0, 2);
        if (action == 1) {
            int room = readInt("Room number: ", 1, 100000);
            LocalDate from = readDate("Block from");
            LocalDate to = readDate("Block to (exclusive)");
            String reason = readLine("Reason: ");
            if (hotel.addMaintenance(room, from, to, reason)) {
                saveQuietly();
                System.out.println("Maintenance block added. Room removed from inventory"
                        + " for those dates.");
            } else {
                System.out.println("Block rejected: invalid dates or an active reservation"
                        + " or existing block overlaps.");
            }
        } else if (action == 2) {
            int room = readInt("Room number: ", 1, 100000);
            LocalDate from = readDate("Block start date");
            if (hotel.removeMaintenance(room, from)) {
                saveQuietly();
                System.out.println("Maintenance block removed.");
            } else {
                System.out.println("No matching block found.");
            }
        }
    }

    private void channelReport() {
        System.out.println("Channel simulation report (simulated sources, no live OTA"
                + " connection or payment processing):");
        long grossAll = 0L;
        long commissionAll = 0L;
        for (Channel channel : Channel.values()) {
            long gross = hotel.channelGrossPaise(channel);
            long commission = hotel.channelCommissionPaise(channel);
            grossAll += gross;
            commissionAll += commission;
            System.out.println(channel + " | Commission " + channel.commissionPercent
                    + "% | Gross room " + rupees(gross) + " | Commission "
                    + rupees(commission) + " | Net room " + rupees(gross - commission));
        }
        System.out.println("All channels | Gross " + rupees(grossAll) + " | Commission "
                + rupees(commissionAll) + " | Net " + rupees(grossAll - commissionAll));
    }

    void run() {
        System.out.println("P10 Hotel Booking System");
        System.out.println("Enhanced: dynamic pricing, 30-day revenue forecast, smart and"
                + " group allocation, loyalty tiers, housekeeping scheduling, maintenance"
                + " blocks, and simulated booking channels with commission. Channels are"
                + " simulated locally; no live OTA connection or payment processing.");
        System.out.println("Repository layer: guests, reservations, and waitlist persist to "
                + DATA_FILE + " (CSV). The repository interface is designed so a JDBC and"
                + " MySQL implementation could replace the CSV file later; this program does"
                + " not claim to use a database.");
        System.out.println("Today is " + hotel.today + ".");
        try {
            while (true) {
                System.out.println();
                System.out.println("1 View rooms and pricing");
                System.out.println("2 Search available rooms");
                System.out.println("3 Register guest");
                System.out.println("4 Search guests");
                System.out.println("5 Book a room");
                System.out.println("6 Modify reservation");
                System.out.println("7 Cancel reservation");
                System.out.println("8 Check in");
                System.out.println("9 Check out");
                System.out.println("10 Housekeeping and room status");
                System.out.println("11 Record payment");
                System.out.println("12 View invoice");
                System.out.println("13 List reservations and waitlist");
                System.out.println("14 Occupancy and revenue report");
                System.out.println("15 Save data now");
                System.out.println("16 Dynamic price quote with factor explanation");
                System.out.println("17 Revenue forecast, recommended prices, overbooking risk");
                System.out.println("18 Group booking with smart room allocation");
                System.out.println("19 Guest loyalty, tiers, points, stay history");
                System.out.println("20 Housekeeping tasks and room status board");
                System.out.println("21 Maintenance blocks");
                System.out.println("22 Channel revenue and commission report");
                System.out.println("0 Exit");
                int choice = readInt("Choose an option: ", 0, 22);
                switch (choice) {
                    case 0:
                        saveQuietly();
                        System.out.println("Data saved to " + DATA_FILE + ". Goodbye.");
                        return;
                    case 1:
                        showRooms();
                        break;
                    case 2:
                        searchAvailable();
                        break;
                    case 3:
                        registerGuest();
                        break;
                    case 4:
                        searchGuests();
                        break;
                    case 5:
                        book();
                        break;
                    case 6:
                        modify();
                        break;
                    case 7:
                        cancel();
                        break;
                    case 8:
                        checkInOut(true);
                        break;
                    case 9:
                        checkInOut(false);
                        break;
                    case 10:
                        housekeeping();
                        break;
                    case 11:
                        pay();
                        break;
                    case 12:
                        invoice();
                        break;
                    case 13:
                        listReservations();
                        break;
                    case 14:
                        reports();
                        break;
                    case 15:
                        saveQuietly();
                        System.out.println("Data saved to " + DATA_FILE + ".");
                        break;
                    case 16:
                        dynamicQuote();
                        break;
                    case 17:
                        revenueForecast();
                        break;
                    case 18:
                        groupBooking();
                        break;
                    case 19:
                        loyalty();
                        break;
                    case 20:
                        housekeepingBoard();
                        break;
                    case 21:
                        maintenance();
                        break;
                    case 22:
                        channelReport();
                        break;
                    default:
                        System.out.println("Unknown option.");
                        break;
                }
            }
        } catch (InputClosed e) {
            saveQuietly();
            System.out.println();
            System.out.println("Input closed. Data saved. Exiting.");
        }
    }

    private static int selftestFailures;

    private static void check(String label, boolean condition) {
        System.out.println((condition ? "PASS " : "FAIL ") + label);
        if (!condition) {
            selftestFailures++;
        }
    }

    private static void checkEquals(String label, long expected, long actual) {
        System.out.println((expected == actual ? "PASS " : "FAIL ") + label + " expected "
                + expected + " got " + actual);
        if (expected != actual) {
            selftestFailures++;
        }
    }

    static int selftest() {
        selftestFailures = 0;
        LocalDate today = LocalDate.of(2026, 12, 17);
        Hotel hotel = new Hotel(today);
        hotel.seedRooms();
        Guest guest = hotel.registerGuest("Test Guest", "test@example.com", "9000000000");
        check("guest registered with id 1", guest != null && guest.id == 1);
        check("duplicate email rejected",
                hotel.registerGuest("Other", "test@example.com", "1") == null);

        Reservation main = hotel.book(guest.id, 101, LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 23), 2, EnumSet.noneOf(ServiceType.class));
        check("booking Dec 20 to 23 succeeds", main != null);
        check("overlapping Dec 22 to 25 rejected",
                hotel.book(guest.id, 101, LocalDate.of(2026, 12, 22),
                        LocalDate.of(2026, 12, 25), 2, EnumSet.noneOf(ServiceType.class)) == null);
        check("adjacent Dec 23 to 25 allowed, checkout day is free",
                hotel.book(guest.id, 101, LocalDate.of(2026, 12, 23),
                        LocalDate.of(2026, 12, 25), 2, EnumSet.noneOf(ServiceType.class)) != null);
        check("adjacent before Dec 18 to 20 allowed",
                hotel.book(guest.id, 101, LocalDate.of(2026, 12, 18),
                        LocalDate.of(2026, 12, 20), 2, EnumSet.noneOf(ServiceType.class)) != null);
        check("capacity exceeded rejected",
                hotel.book(guest.id, 101, LocalDate.of(2027, 2, 1),
                        LocalDate.of(2027, 2, 2), 3, EnumSet.noneOf(ServiceType.class)) == null);
        check("zero-night stay rejected",
                hotel.book(guest.id, 102, LocalDate.of(2027, 2, 1),
                        LocalDate.of(2027, 2, 1), 1, EnumSet.noneOf(ServiceType.class)) == null);

        checkEquals("weekday peak nightly Standard paise", 419860L,
                Hotel.nightlyPaise(RoomType.STANDARD, LocalDate.of(2026, 12, 18)));
        checkEquals("Saturday peak nightly Standard paise", 524825L,
                Hotel.nightlyPaise(RoomType.STANDARD, LocalDate.of(2026, 12, 19)));
        checkEquals("weekday off-season nightly Standard paise", 299900L,
                Hotel.nightlyPaise(RoomType.STANDARD, LocalDate.of(2026, 8, 3)));
        checkEquals("weekday shoulder nightly Deluxe paise", 574885L,
                Hotel.nightlyPaise(RoomType.DELUXE, LocalDate.of(2026, 10, 5)));

        Quote quote = hotel.quote(RoomType.STANDARD, LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 20), 2, EnumSet.of(ServiceType.BREAKFAST));
        checkEquals("invoice room paise Fri plus Sat peak", 944685L, quote.roomPaise);
        checkEquals("invoice breakfast paise 2 guests 2 nights", 199600L, quote.servicesPaise);
        checkEquals("invoice GST paise", 137314L, quote.taxPaise);
        checkEquals("invoice total paise", 1281599L, quote.totalPaise);

        checkEquals("cancel percent 7 days", 0L, Hotel.cancellationPercent(7));
        checkEquals("cancel percent 6 days", 25L, Hotel.cancellationPercent(6));
        checkEquals("cancel percent 3 days", 25L, Hotel.cancellationPercent(3));
        checkEquals("cancel percent 2 days", 50L, Hotel.cancellationPercent(2));
        checkEquals("cancel percent 1 day", 50L, Hotel.cancellationPercent(1));
        Hotel feeHotel = new Hotel(today);
        feeHotel.seedRooms();
        Guest feeGuest = feeHotel.registerGuest("Fee Guest", "fee@example.com", "2");
        Reservation feeRes = feeHotel.book(feeGuest.id, 101, LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 23), 2, EnumSet.noneOf(ServiceType.class));
        long expectedFee = Math.round(feeHotel.invoice(feeRes).roomPaise * 0.25);
        checkEquals("cancel fee 4 days before is 25 percent of room total", expectedFee,
                feeHotel.cancel(feeRes.id));
        check("cancelled room becomes bookable again",
                feeHotel.book(feeGuest.id, 101, LocalDate.of(2026, 12, 21),
                        LocalDate.of(2026, 12, 23), 2, EnumSet.noneOf(ServiceType.class)) != null);
        Reservation sameDay = feeHotel.book(feeGuest.id, 102, today, today.plusDays(2), 2,
                EnumSet.noneOf(ServiceType.class));
        checkEquals("same-day cancel fee is first locked night",
                Math.round(feeHotel.invoice(sameDay).roomPaise / 2.0),
                feeHotel.cancellationFee(sameDay));

        Hotel stayHotel = new Hotel(today);
        stayHotel.seedRooms();
        Guest stayGuest = stayHotel.registerGuest("Stay Guest", "stay@example.com", "3");
        Reservation stay = stayHotel.book(stayGuest.id, 201, today, today.plusDays(2), 2,
                EnumSet.of(ServiceType.SPA));
        long stayTotal = stayHotel.invoice(stay).totalPaise;
        check("partial payment accepted", stayHotel.pay(stay.id, 100000L));
        checkEquals("balance after partial payment", stayTotal - 100000L, stayHotel.balance(stay));
        check("overpayment rejected", !stayHotel.pay(stay.id, stayTotal));
        check("check-in on arrival day", stayHotel.checkIn(stay.id));
        check("room occupied after check-in",
                stayHotel.rooms.get(201).status == RoomStatus.OCCUPIED);
        check("double check-in rejected", !stayHotel.checkIn(stay.id));
        check("check-out succeeds", stayHotel.checkOut(stay.id));
        check("room cleaning after check-out",
                stayHotel.rooms.get(201).status == RoomStatus.CLEANING);

        Hotel waitHotel = new Hotel(today);
        waitHotel.addRoom(301, RoomType.SUITE, 3);
        Guest first = waitHotel.registerGuest("First", "first@example.com", "4");
        Guest second = waitHotel.registerGuest("Second", "second@example.com", "5");
        Reservation suite = waitHotel.bookAny(first.id, RoomType.SUITE, today.plusDays(10),
                today.plusDays(12), 2, EnumSet.noneOf(ServiceType.class));
        check("only suite booked", suite != null);
        check("second suite booking finds no room",
                waitHotel.bookAny(second.id, RoomType.SUITE, today.plusDays(10),
                        today.plusDays(12), 2, EnumSet.noneOf(ServiceType.class)) == null);
        waitHotel.joinWaitlist(second.id, RoomType.SUITE, today.plusDays(10), today.plusDays(12), 2);
        waitHotel.cancel(suite.id);
        List<Reservation> promoted = waitHotel.promoteWaitlist();
        check("waitlist promoted after cancellation",
                promoted.size() == 1 && promoted.get(0).guestId == second.id
                        && waitHotel.waitlist.isEmpty());

        Hotel reportHotel = new Hotel(today);
        reportHotel.addRoom(101, RoomType.STANDARD, 1);
        reportHotel.addRoom(102, RoomType.STANDARD, 1);
        Guest reportGuest = reportHotel.registerGuest("Report", "report@example.com", "6");
        reportHotel.book(reportGuest.id, 101, LocalDate.of(2026, 8, 3),
                LocalDate.of(2026, 8, 5), 2, EnumSet.noneOf(ServiceType.class));
        LocalDate from = LocalDate.of(2026, 8, 3);
        LocalDate to = LocalDate.of(2026, 8, 5);
        checkEquals("report room nights sold", 2L, reportHotel.roomNightsSold(from, to));
        checkEquals("report room revenue equals locked dynamic room total",
                reportHotel.reservations.values().iterator().next().lockedRoomPaise,
                reportHotel.roomRevenuePaise(from, to));
        long sold = reportHotel.roomNightsSold(from, to);
        long available = 2L * ChronoUnit.DAYS.between(from, to);
        checkEquals("report ADR paise", Math.round(reportHotel.roomRevenuePaise(from, to) / 2.0),
                Math.round(reportHotel.roomRevenuePaise(from, to) / (double) sold));
        checkEquals("report RevPAR paise",
                Math.round(reportHotel.roomRevenuePaise(from, to) / 4.0),
                Math.round(reportHotel.roomRevenuePaise(from, to) / (double) available));

        try {
            Path temp = Files.createTempFile("hotel-selftest", ".csv");
            Hotel persistHotel = new Hotel(today);
            persistHotel.seedRooms();
            Guest persistGuest = persistHotel.registerGuest("Persist Guest",
                    "persist@example.com", "7");
            Reservation persistRes = persistHotel.book(persistGuest.id, 301, today.plusDays(3),
                    today.plusDays(5), 3, EnumSet.of(ServiceType.BREAKFAST, ServiceType.SPA));
            persistHotel.pay(persistRes.id, 250000L);
            persistHotel.joinWaitlist(persistGuest.id, RoomType.SUITE, today.plusDays(3),
                    today.plusDays(5), 3);
            CsvHotelRepository repo = new CsvHotelRepository(temp);
            repo.save(persistHotel);
            Hotel loaded = new Hotel(today);
            loaded.seedRooms();
            check("persistence load returns true", repo.load(loaded));
            checkEquals("persistence guest count", 1L, loaded.guests.size());
            checkEquals("persistence reservation count", 1L, loaded.reservations.size());
            Reservation loadedRes = loaded.reservations.get(persistRes.id);
            check("persistence reservation fields round-trip", loadedRes != null
                    && loadedRes.roomNumber == 301 && loadedRes.guests == 3
                    && loadedRes.checkIn.equals(today.plusDays(3))
                    && loadedRes.services.contains(ServiceType.BREAKFAST)
                    && loadedRes.services.contains(ServiceType.SPA));
            checkEquals("persistence paid amount round-trip", 250000L, loadedRes.paidPaise);
            checkEquals("persistence waitlist round-trip", 1L, loaded.waitlist.size());
            check("persistence sequence continues without id clash",
                    loaded.nextReservationId == persistRes.id + 1);
            checkEquals("persistence locked dynamic price round-trip",
                    persistRes.lockedRoomPaise, loadedRes.lockedRoomPaise);
            check("persistence channel round-trip", loadedRes.channel == persistRes.channel);
            Files.deleteIfExists(temp);
        } catch (IOException e) {
            check("persistence round-trip completed without IOException: " + e.getMessage(), false);
        }


        Hotel dynHotel = new Hotel(today);
        dynHotel.seedRooms();
        Guest dynGuest = dynHotel.registerGuest("Dyn Guest", "dyn@example.com", "8");
        dynGuest.loyaltyPoints = 2400;
        check("loyalty tier Gold at 2400 points", dynGuest.tier() == LoyaltyTier.GOLD);
        check("loyalty tier Silver boundary", LoyaltyTier.of(500) == LoyaltyTier.SILVER);
        check("loyalty tier Platinum boundary", LoyaltyTier.of(5000) == LoyaltyTier.PLATINUM);
        Quote dynQuote = dynHotel.dynamicQuote(dynGuest.id, RoomType.STANDARD,
                LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 27), 2,
                EnumSet.noneOf(ServiceType.class), Channel.OTA, 500);
        check("dynamic quote explains factors", dynQuote.factors.size() >= 6);
        checkEquals("OTA commission is 18 percent of room total",
                Math.round(dynQuote.roomPaise * 0.18), dynQuote.commissionPaise);
        checkEquals("net room equals gross minus commission",
                dynQuote.roomPaise - dynQuote.commissionPaise, dynQuote.netRoomPaise());
        check("length multiplier 7 nights", Hotel.lengthMultiplier(7) == 0.88);
        check("lead multiplier early bird", dynHotel.leadMultiplier(today.plusDays(40)) == 0.92);
        check("lead multiplier last minute", dynHotel.leadMultiplier(today.plusDays(1)) == 1.12);
        check("forecast deterministic", Hotel.forecastOccupancyPercent(LocalDate.of(2027, 1, 15))
                == Hotel.forecastOccupancyPercent(LocalDate.of(2027, 1, 15)));
        check("forecast 30 days", dynHotel.forecast(30).size() == 30);
        check("forecast ADR positive", dynHotel.forecastAdrPaise(30) > 0);
        checkEquals("overbooking allowance 12 rooms", 1L, dynHotel.overbookingAllowance());
        check("walk risk rises with overbooking",
                dynHotel.walkRiskPercent(2) > dynHotel.walkRiskPercent(0));
        Reservation dynRes = dynHotel.bookAny(dynGuest.id, RoomType.STANDARD,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 12), 2,
                EnumSet.noneOf(ServiceType.class), Channel.OTA, 1, 500);
        check("dynamic booking locks price", dynRes != null && dynRes.lockedRoomPaise > 0);
        checkEquals("points redeemed deducted from guest", 1900L, dynGuest.loyaltyPoints);
        checkEquals("invoice uses locked room total", dynRes.lockedRoomPaise,
                dynHotel.invoice(dynRes).roomPaise);
        checkEquals("channel commission report matches booking",
                Math.round(dynRes.lockedRoomPaise * 0.18),
                dynHotel.channelCommissionPaise(Channel.OTA));

        Hotel groupHotel = new Hotel(today);
        groupHotel.seedRooms();
        Guest groupGuest = groupHotel.registerGuest("Group", "group@example.com", "9");
        List<Reservation> group = groupHotel.bookGroup(groupGuest.id, RoomType.STANDARD, 3,
                today.plusDays(20), today.plusDays(22), 2,
                EnumSet.noneOf(ServiceType.class), Channel.CORPORATE, 1);
        checkEquals("group booking books 3 rooms", 3L, group.size());
        check("group rooms share group id and floor",
                group.get(0).groupId > 0
                        && group.get(0).groupId == group.get(2).groupId
                        && groupHotel.rooms.get(group.get(0).roomNumber).floor == 1
                        && groupHotel.rooms.get(group.get(2).roomNumber).floor == 1);
        check("group allocation adjacent rooms",
                Math.abs(group.get(0).roomNumber - group.get(1).roomNumber) == 1
                        || Math.abs(group.get(1).roomNumber - group.get(2).roomNumber) == 1);
        check("impossible group booking books nothing",
                groupHotel.bookGroup(groupGuest.id, RoomType.SUITE, 5, today.plusDays(20),
                        today.plusDays(22), 2, EnumSet.noneOf(ServiceType.class),
                        Channel.DIRECT, 3).isEmpty());

        Hotel opsHotel = new Hotel(today);
        opsHotel.seedRooms();
        Guest opsGuest = opsHotel.registerGuest("Ops", "ops@example.com", "10");
        check("maintenance block added",
                opsHotel.addMaintenance(101, today.plusDays(5), today.plusDays(8), "Repair"));
        check("booking overlapping maintenance rejected",
                opsHotel.book(opsGuest.id, 101, today.plusDays(6), today.plusDays(7), 1,
                        EnumSet.noneOf(ServiceType.class)) == null);
        check("booking adjacent to maintenance allowed",
                opsHotel.book(opsGuest.id, 101, today.plusDays(8), today.plusDays(9), 1,
                        EnumSet.noneOf(ServiceType.class)) != null);
        check("maintenance overlapping active reservation rejected",
                !opsHotel.addMaintenance(101, today.plusDays(8), today.plusDays(10), "Paint"));
        check("maintenance block removed", opsHotel.removeMaintenance(101, today.plusDays(5)));
        Reservation opsStay = opsHotel.book(opsGuest.id, 201, today, today.plusDays(2), 2,
                EnumSet.noneOf(ServiceType.class));
        opsHotel.checkIn(opsStay.id);
        check("housekeeping stayover task generated",
                opsHotel.housekeepingTasks().stream()
                        .anyMatch(task -> task.roomNumber == 201
                                && task.kind.equals("STAYOVER_REFRESH")));
        int pointsBefore = opsGuest.loyaltyPoints;
        opsHotel.checkOut(opsStay.id);
        check("loyalty points earned at checkout",
                opsGuest.loyaltyPoints > pointsBefore && opsStay.pointsEarned > 0);
        checkEquals("lifetime nights tracked", 2L, opsGuest.lifetimeNights);
        check("housekeeping checkout task after checkout",
                opsHotel.housekeepingTasks().stream()
                        .anyMatch(task -> task.roomNumber == 201
                                && task.kind.equals("CHECKOUT_CLEAN")));

        System.out.println(selftestFailures == 0
                ? "Selftest: all checks passed."
                : "Selftest: " + selftestFailures + " check(s) failed.");
        return selftestFailures;
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("selftest")) {
            System.exit(selftest() == 0 ? 0 : 1);
        }
        Hotel hotel = new Hotel(LocalDate.now());
        hotel.seedRooms();
        CsvHotelRepository repository = new CsvHotelRepository(DATA_FILE);
        boolean loaded = false;
        try {
            loaded = repository.load(hotel);
        } catch (IOException | RuntimeException e) {
            System.out.println("Existing data file could not be read (" + e.getMessage()
                    + "). Starting with sample data.");
        }
        if (!loaded || hotel.guests.isEmpty()) {
            hotel.seedSampleData();
            System.out.println("No saved data found. Loaded sample rooms, guests, and reservations.");
        } else {
            System.out.println("Loaded saved guests, reservations, and waitlist from " + DATA_FILE + ".");
        }
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            new P10_Hotel_Booking_System(scanner, hotel, repository).run();
        }
    }
}
