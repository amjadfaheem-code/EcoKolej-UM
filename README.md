🌱 EcoKolej-UM
**Campus Sustainability, Habit Tracking & Zero-Waste Surplus Sharing Platform**

HERE IS THE LINK TO OUR PROJECT REPORT:
https://drive.google.com/drive/folders/1TbnI-1AJBhqgkRIGUlKPAM06W9ujZi73

EcoKolej-UM is a dual-mode (CLI + Built-in HTTP Web Dashboard) Java application built with pure Object-Oriented Programming principles for residential college communities at Universiti Malaya.


Key Features
* **Dual-Mode Interface:** Seamless switching between a Java Terminal CLI and a live Web Dashboard (`http://localhost:8080`) powered by Java's built-in `HttpServer`.
* **Eco-Habit Logging & Gamification:** Residents earn EcoPoints (`+20` Transport, `+15` Zero Waste, `+10` Energy) and unlock dynamic dashboard ranks (*Eco Starter*, *Green Warrior*, *Eco Champion*).
* **Zero-Waste Surplus Exchange:** Students can post surplus food/items with pickup locations and claim available items (`+10` bonus EcoPoints).
* **EcoAI Sustainability Assistant:** Integrated with ILMU AI API (with automatic offline fallback support).
* **Committee Admin Controls:** Role-based access (`EcoCommittee`) to delete invalid records and export official sustainability reports (`report.txt`).
* **Persistent File Storage:** Automatically saves and restores user profiles and community records using `users.txt` and `records.txt`.


OOP Architecture (12 Classes)
* **Inheritance & Polymorphism:** Abstract `User` superclass extended by `Student` and `EcoCommittee`; abstract `EcoRecord` superclass extended by `HabitLog` and `SurplusItem`.
* **Encapsulation & Custom Exceptions:** Protected/private fields with validated mutators and custom `AIServiceException` handling.
* **Core & Infrastructure:** `EcoManager`, `Main`, `WebServer`, `FileStorage`, and `AIHelper`.

How to Run Locally
1. Clone the repository and open the root `EcoKolej-UM` folder in any Java IDE (IntelliJ IDEA, VS Code, NetBeans, or Eclipse).
2. *(Optional)* Create a `config.txt` file in the root folder containing `API_KEY=your_ilmu_api_key` to enable live AI responses (otherwise, offline fallback mode runs automatically).
3. Run `src/main/java/Main.java`.
4. Enter `1` in the console to launch the web server, then open **`http://localhost:8080`** in your browser.
