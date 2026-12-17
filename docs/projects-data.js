"use strict";
(function () {
  var jpdProjects = [
    {
      rank: 1,
      name: "To-Do List",
      level: "Basic",
      tier: 1,
      status: "complete",
      code: "P1_To_Do_List.java",
      demo: "",
      description: "Menu-driven task list with add, view, remove, and update.",
      tags: ["ArrayList", "loops", "validated input"]
    },
    {
      rank: 2,
      name: "Number Guessing Game",
      level: "Basic",
      tier: 1,
      status: "complete",
      code: "P2_Number_Guessing_Game.java",
      demo: "",
      description: "Guess a random number between 1 and 100 with too-high and too-low hints.",
      tags: ["Random", "loops", "conditionals"]
    },
    {
      rank: 3,
      name: "Temperature Converter",
      level: "Basic",
      tier: 1,
      status: "complete",
      code: "P3_Temperature_Converter.java",
      demo: "",
      description: "Convert between Celsius, Fahrenheit, and Kelvin with absolute-zero validation.",
      tags: ["methods", "switch", "formatting"]
    },
    {
      rank: 4,
      name: "Tic-Tac-Toe Game",
      level: "Intermediate",
      tier: 2,
      status: "complete",
      code: "P4_Tic_Tac_Toe_Game.java",
      demo: "tic-tac-toe.html",
      description: "Two-player Tic-Tac-Toe with a Swing graphical interface.",
      tags: ["Swing", "event handling", "win detection"]
    },
    {
      rank: 5,
      name: "Hospital Management System",
      level: "Intermediate",
      tier: 2,
      status: "complete",
      code: "P5_Hospital_Management_System.java",
      demo: "hospital-management.html",
      description: "Patient, doctor, and staff records with blood group, phone, and condition, patient add, update, and delete, appointments, admission, discharge, billing, and a dashboard. Console plus Swing GUI dashboard mode.",
      tags: ["OOP", "inheritance", "HashMap", "ArrayList", "Swing"]
    },
    {
      rank: 6,
      name: "Chat Application",
      level: "Intermediate+",
      tier: 3,
      status: "complete",
      code: "P6_Chat_Application.java",
      demo: "chat-application.html",
      description: "Client-server chat over Java sockets: unique usernames, broadcast, private messages, online user list, and a thread pool server.",
      tags: ["sockets", "multithreading", "ConcurrentHashMap"]
    },
    {
      rank: 7,
      name: "Weather App",
      level: "Advanced",
      tier: 4,
      status: "complete",
      code: "P7_Weather_App.java",
      demo: "weather-app.html",
      description: "City search, current conditions, 5-day forecast, unit toggle, comparison, favorites, alerts, and statistics for ten cities on labeled sample data, with optional live OpenWeatherMap fetching.",
      tags: ["interfaces", "records", "streams", "HTTP client", "JSON parsing"]
    },
    {
      rank: 8,
      name: "E-commerce System",
      level: "Advanced",
      tier: 4,
      status: "complete",
      code: "P8_Ecommerce_System.java",
      demo: "ecommerce-system.html",
      description: "Catalog, search, filter, sort, cart, coupons, checkout with GST and delivery rules, orders, cancellation with stock restore, wishlist, reviews, admin restock, and sales statistics. Self-contained Java core logic in layered classes, no web framework.",
      tags: ["domain modeling", "collections", "money math", "layered design"]
    },
    {
      rank: 9,
      name: "Face Recognition Attendance",
      level: "Advanced+",
      tier: 5,
      status: "complete",
      code: "P9_Face_Recognition_Attendance.java",
      demo: "face-recognition-attendance.html",
      description: "Synthetic 24x24 faces pass through alignment, contrast stretch, histogram equalization, and brightness normalization into 128-dimension intensity and gradient embeddings. k-NN weighted voting, confidence and margin checks, ROC and EER calibration, liveness challenges, attendance analytics, and CSV reports. Synthetic data only; no camera or OpenCV.",
      tags: ["image preprocessing", "embeddings", "ROC calibration", "liveness"]
    },
    {
      rank: 10,
      name: "Hotel Booking System",
      level: "Advanced+",
      tier: 5,
      status: "complete",
      code: "P10_Hotel_Booking_System.java",
      demo: "hotel-booking-system.html",
      description: "Rooms by type with amenities and capacity, date availability with correct overlap rules, seasonal and weekend pricing, guests, reservations with modify, cancel fees, waitlist promotion, check-in and check-out, housekeeping, extra services, exact paise billing with GST and partial payments, occupancy, ADR, and RevPAR reports. Guests and reservations persist through a repository layer to a CSV data file designed for a later JDBC swap; no database claim.",
      tags: ["date logic", "repository layer", "file persistence", "revenue reports"]
    },
    {
      rank: 11,
      name: "AI Chatbot",
      level: "Expert",
      tier: 6,
      status: "upcoming",
      code: "",
      demo: "",
      description: "Planned in the twelve-project roadmap: intent matching, tokenization, context, and trained responses.",
      tags: ["NLP", "tokenization"]
    },
    {
      rank: 12,
      name: "Social Media App",
      level: "Expert+",
      tier: 7,
      status: "upcoming",
      code: "",
      demo: "",
      description: "Planned finale of the twelve-project roadmap: users, posts, likes, comments, follows, feed generation, and notifications.",
      tags: ["graphs", "feed ranking"]
    }
  ];
  var jpdData = {
    projects: jpdProjects,
    levels: ["Basic", "Intermediate", "Intermediate+", "Advanced", "Advanced+", "Expert", "Expert+"],
    codeBaseUrl: "https://github.com/princeshahgithub/JAVA-Projects/blob/main/"
  };
  if (typeof window !== "undefined") {
    window.javaProjectsData = jpdData;
  }
  if (typeof module !== "undefined" && module.exports) {
    module.exports = jpdData;
  }
})();
