# JAVA-Projects

A collection of twelve Java projects growing from basic to expert level, built one project at a time. All 12 of 12 projects are complete. The original roadmap is finished, basic to expert.

Live showcase: https://princeshahgithub.github.io/JAVA-Projects/

The showcase home page includes a Three.js 3D ranking visualization: all twelve projects as pillars in rank order, taller and brighter for higher levels, now all twelve solid and glowing with the roadmap complete, and each live demo carries a small rank badge showing its pillar among the twelve. Three.js loads from a pinned CDN; if the CDN or WebGL is unavailable, the visualization hides itself and the showcase and demos work as before.

## Web showcase stack

The site is hosted on GitHub Pages, which serves static files only, so there is no Node server and no build step in production. The precise stack is:

- `docs/projects-data.js` is the single source of truth for all twelve projects: rank, name, level, status, code and demo links, description, and tech tags. The showcase, the Three.js ranking, and every demo rank badge read from it.
- The showcase renders with React 18 and ReactDOM production builds loaded from a pinned CDN, written with `React.createElement` so no in-browser Babel or build pipeline is needed. It provides project search plus level and status filters and the progress bar. If the React CDN is unavailable or JavaScript is disabled, a static project list with the same links remains on the page, so the showcase never goes blank.
- Three.js, also pinned on a CDN, draws the 3D ranking hero and the per-demo rank badges, with the fallback described above.
- The nine live demos (P4 to P12) load the shared project data for their rank badges. Most keep vanilla JavaScript logic; the P8 shop, P12 social feed, and the showcase itself render with React, and P10 and P12 add Three.js scenes.
- Node.js is used only as local validation tooling, never as a server. With Node 18 or newer, run `node tools/validate-site.js` (or `npm run validate`) to check the shared data integrity, that code and demo links resolve to real files, and that the site files carry no comments, emojis, or browser-global name collisions. The validator has zero dependencies.
- Local JavaScript assets are referenced with a version query string (for example `rank-badge.js?v=10`) so browsers fetch fresh code instead of serving a cached copy after an update. Whenever any file under `docs/` ending in `.js` changes, bump that version number in every HTML file that loads it; the validator enforces that local scripts stay versioned.

## Projects

| Project | Level | Description | Run |
| --- | --- | --- | --- |
| [P1 To-Do List](P1_To_Do_List.java) | Basic | Menu-driven task list with add, view, remove, and update, using `ArrayList` | `javac P1_To_Do_List.java && java P1_To_Do_List` |
| [P2 Number Guessing Game](P2_Number_Guessing_Game.java) | Basic | Guess a random number between 1 and 100 with too-high and too-low hints | `javac P2_Number_Guessing_Game.java && java P2_Number_Guessing_Game` |
| [P3 Temperature Converter](P3_Temperature_Converter.java) | Basic | Convert between Celsius, Fahrenheit, and Kelvin with absolute-zero validation | `javac P3_Temperature_Converter.java && java P3_Temperature_Converter` |
| [P4 Tic-Tac-Toe Game](P4_Tic_Tac_Toe_Game.java) | Intermediate | Two-player Tic-Tac-Toe with a Swing graphical interface. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/tic-tac-toe.html) | `javac P4_Tic_Tac_Toe_Game.java && java P4_Tic_Tac_Toe_Game` |
| [P5 Hospital Management System](P5_Hospital_Management_System.java) | Intermediate | Patient, doctor, and staff records with blood group, phone, and condition, patient add/update/delete, appointments, admission, discharge, billing, and a dashboard, using OOP and collections. Console by default, Swing GUI dashboard with the gui argument. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/hospital-management.html) | `javac P5_Hospital_Management_System.java && java P5_Hospital_Management_System` or `java P5_Hospital_Management_System gui` |
| [P6 Chat Application](P6_Chat_Application.java) | Intermediate+ | Client-server chat over Java sockets with a thread pool server, unique usernames, broadcast messages, private messages with `/pm`, `/users`, `/help`, `/quit`, join and leave notices, and timestamped chat logging. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/chat-application.html) | `javac P6_Chat_Application.java && java P6_Chat_Application server` then in other terminals `java P6_Chat_Application client` |
| [P7 Weather App](P7_Weather_App.java) | Advanced | City search with partial matches, current conditions, 5-day forecast, Celsius/Fahrenheit and km/h/mph toggle, city comparison, favorites, weather alerts, and dataset statistics for ten cities. Runs on clearly labeled built-in sample data by default; set `OPENWEATHER_API_KEY` to fetch live OpenWeatherMap data with sample fallback. Concepts: interfaces, records, streams, HTTP client, JSON parsing. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/weather-app.html) | `javac P7_Weather_App.java && java P7_Weather_App` |
| [P8 E-commerce System](P8_Ecommerce_System.java) | Advanced | Catalog of 15 products with search, category filter, and sorting, cart with quantity updates, coupons (WELCOME10, SAVE500, FEST20), checkout invoice with 18 percent GST after discount and Rs 79 delivery free at Rs 999 or more, order history, cancellation with stock restore, wishlist, reviews, admin add/restock, and sales statistics. Money is tracked in paise for exact two-decimal totals. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/ecommerce-system.html) | `javac P8_Ecommerce_System.java && java P8_Ecommerce_System` or `java P8_Ecommerce_System selftest` |
| [P9 Face Recognition Attendance](P9_Face_Recognition_Attendance.java) | Advanced+ | Enroll people from synthetic 24x24 grayscale faces with five lighting and pose samples each, preprocess scans with centroid alignment, contrast stretch, histogram equalization, and brightness normalization, extract 128-dimension intensity and gradient embeddings, match by k-NN weighted voting with confidence and margin checks, calibrate thresholds with genuine and impostor distributions, ROC points, FAR, FRR, and EER, verify liveness with blink, turn, and smile challenges that reject static photo replay, and view attendance streaks, punctuality, department weekday heatmaps, anomaly flags, monthly reports, and CSV export. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/face-recognition-attendance.html) | `javac P9_Face_Recognition_Attendance.java && java P9_Face_Recognition_Attendance` or `java P9_Face_Recognition_Attendance selftest` |
| [P10 Hotel Booking System](P10_Hotel_Booking_System.java) | Advanced+ | Twelve rooms with dynamic pricing: demand forecast occupancy, booking lead time, length-of-stay, and loyalty tier factors explained on every quote, 30-day revenue forecast with recommended prices, forecast ADR and RevPAR, and overbooking allowance with walk-risk estimates, smart room allocation by floor preference, adjacency, and fragmentation, group bookings, loyalty tiers (Silver, Gold, Platinum) with points earn and redeem, housekeeping task scheduling, maintenance blocks, simulated direct, OTA, walk-in, and corporate channels with commission and net revenue, plus the original overlap rules, cancellation tiers, waitlist, GST invoice, and CSV repository persistence. The live demo adds a Three.js 3D hotel building with room status by date. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/hotel-booking-system.html) | `javac P10_Hotel_Booking_System.java && java P10_Hotel_Booking_System` or `java P10_Hotel_Booking_System selftest` |
| [P11 AI Chatbot](P11_AI_Chatbot.java) | Expert | NLP pipeline (tokenization, stopword removal, stemming, bigrams) feeding TF-IDF features into a Multinomial Naive Bayes intent classifier trained on a built-in corpus of 12 intents, with entity extraction, sentiment scoring, dialogue context slots and follow-ups, low-confidence clarification, a teachable fallback persisted to `chatbot-learned.csv`, runtime training with `/train`, and held-out evaluation with accuracy, per-intent precision and recall, and confusion pairs. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/ai-chatbot.html) | `javac P11_AI_Chatbot.java && java P11_AI_Chatbot` or `java P11_AI_Chatbot selftest` |
| [P12 Social Media App](P12_Social_Media_App.java) | Expert+ | Finale: directed follow graph, posts with hashtags and mentions, likes, comments, shares, expiring stories, notifications, direct messages, search, trending hashtags, feed ranking from recency decay, engagement, affinity, and followed boost with every score explained, friend suggestions by mutual followers and BFS graph distance, block and mute, profanity filtering with a moderation queue, engagement analytics, and CSV persistence. The live demo is a genuine React feed with a Three.js social graph. [Live demo](https://princeshahgithub.github.io/JAVA-Projects/social-media-app.html) | `javac P12_Social_Media_App.java && java P12_Social_Media_App` or `java P12_Social_Media_App selftest` |

P4 opens a graphical window, so it needs a desktop environment with a display. The other projects run in the terminal. P6 needs one terminal for the server and one terminal per client; clients connect to localhost port 12345 by default, or pass a host and port: `java P6_Chat_Application client <host> <port>`. Chat commands: `/pm <user> <message>`, `/users`, `/help`, `/quit`. P7 runs on a built-in sample dataset for ten cities and says so in the program; it is not live weather. To fetch live data from OpenWeatherMap instead, set an API key before running: `export OPENWEATHER_API_KEY=your_key_here` then `java P7_Weather_App`. If the live fetch fails, P7 falls back to the sample data with a clear message. Live demos are JavaScript recreations that mirror the Java programs; the `.java` files are the real projects.

P8 note on scope: the original roadmap named Spring Boot and Hibernate for the e-commerce project. This repository builds the real e-commerce core logic self-contained in one Java file with layered classes (catalog repository, cart, coupon rules, checkout service, orders, inventory), and does not claim to use Spring Boot, Hibernate, a database, or a payment gateway. The same domain model could sit behind a Spring Boot and Hibernate layer later. Run `java P8_Ecommerce_System selftest` to verify the cart, coupon, GST, delivery, stock, and cancellation math.

P9 note on scope: the original roadmap named OpenCV and JavaCV for face recognition. This repository has no camera or native dependencies, so the program builds the real recognition pipeline on generated synthetic face images: structured eyes, nose, mouth, hair, and identity texture, image preprocessing, 128-dimension embeddings, k-NN matching, calibration, liveness simulation, and attendance analytics. It does not claim to use a camera, OpenCV, JavaCV, or real biometric data. Run `java P9_Face_Recognition_Attendance selftest` to verify preprocessing invariants, embedding norm, genuine and impostor separation, EER range, liveness accept and replay rejection, duplicate prevention, late marking, streaks, and punctuality.

P10 note on scope: the original roadmap named JDBC and MySQL for the hotel booking project. This repository keeps the same layered shape a JDBC version would use: domain classes, a hotel service, and a `HotelRepository` interface. The shipped implementation persists guests, reservations, and the waitlist to a local `hotel-data.csv` file and reloads them on startup, seeding sample data when no file exists, so a JDBC and MySQL implementation could replace the CSV repository later without changing the booking logic. It does not claim to use JDBC, MySQL, or any database server, and `hotel-data.csv` is runtime data excluded by `.gitignore`. Booking channels are simulated locally for commission and net-revenue reporting; there is no live OTA connection or payment processing. Run `java P10_Hotel_Booking_System selftest` to verify overlap and maintenance edge cases, dynamic price factors, forecast determinism, overbooking risk, group allocation, loyalty points, channel commission, housekeeping tasks, cancellation tiers, invoice math, and versioned CSV persistence that still loads older files.


P11 note on scope: the original roadmap named NLP and TensorFlow for the chatbot. This repository builds the real machine learning core self-contained in pure Java: TF-IDF vectorization and a Multinomial Naive Bayes classifier trained at startup on a built-in corpus, plus a dialogue manager with context slots and a teachable fallback. It does not claim to use TensorFlow, a large language model, or any network service. Learned answers persist to `chatbot-learned.csv`, excluded by `.gitignore`. Run `java P11_AI_Chatbot selftest` to verify the tokenizer, stemmer, classifier predictions, calculator, entities, sentiment, context follow-ups, learning persistence, and held-out accuracy.

P12 note on scope: the original roadmap named Spring Boot and ReactJS for the social media finale. This repository builds the real social network core self-contained in one Java file (follow graph, feed ranking, suggestions, trending, notifications, messages, moderation, analytics, CSV persistence) and the live demo is a genuine React frontend with a Three.js social graph visualization. It does not claim a Spring Boot backend, a database server, or a live multi-user network; demo state lives in the page and the Java program persists to `social-data.csv`, excluded by `.gitignore`. Run `java P12_Social_Media_App selftest` to verify feed ranking order, suggestion mutual counts and graph distance, trending hashtags, mention notifications, block behavior, story expiry, profanity moderation, and persistence roundtrip.

## Getting Started

You need a Java Development Kit (JDK) 17 or newer. Check your version:

```bash
java -version
javac -version
```

Clone the repository and run any project:

```bash
git clone https://github.com/princeshahgithub/JAVA-Projects.git
cd JAVA-Projects
javac P5_Hospital_Management_System.java
java P5_Hospital_Management_System
java P5_Hospital_Management_System gui
```

## Roadmap

Complete. All twelve projects from the original plan are built, merged, and live with showcase cards and playable demos from P4 onward, in increasing difficulty from Basic to Expert+.

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.
