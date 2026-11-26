# 🚌 BusFinder – Bus Search & Comparison Platform

BusFinder is a web-based bus search and comparison application designed to make finding bus journeys easier and more convenient.

The platform aims to bring bus travel options from multiple providers, including TGSRTC, redBus, and AbhiBus, into one place so users can search routes, explore schedules, compare travel options, and access booking platforms.

## 🚀 Project Overview

BusFinder allows users to:
- Search for buses using source and destination.
- Select their preferred travel date.
- Explore bus stops and journey schedules.
- View available journey options.
- Compare bus travel options across different providers as integrations become available.

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming |
| Spring Boot | Backend framework |
| HTML5 | Website structure |
| CSS3 | Website styling |
| JavaScript | Frontend functionality |
| GTFS | TGSRTC transit data |
| Maven | Project management |

## ✨ Current Features

- Responsive website interface.
- Source and destination search.
- Destination autocomplete dropdown.
- TGSRTC GTFS static data integration.
- Bus stop information API.
- Journey search API.
- Spring Boot REST API integration.

## 🔗 API Endpoints

### 1. Get All Bus Stops

```http
GET /api/stops
```

### 2. Search Bus Stops by Name

```http
GET /api/stops?name=Hyderabad
```

### 3. Search Journeys

```http
GET /api/journeys/search?from=Charminar&to=Uppal&date=2026-11-27
```

## 📂 Project Structure

```text
BusFinder/
│
├── src/
│   ├── main/
│   │   ├── java/com/busfinder/busfinder/
│   │   │   ├── HomeController.java
│   │   │   ├── StopsController.java
│   │   │   ├── JourneyController.java
│   │   │   └── service/
│   │   │       ├── StopsService.java
│   │   │       └── JourneyService.java
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       │   └── index.html
│   │       └── gtfs/
│   │           ├── stops.txt
│   │           ├── routes.txt
│   │           ├── trips.txt
│   │           ├── stop_times.txt
│   │           ├── calendar.txt
│   │           ├── agency.txt
│   │           ├── feed_info.txt
│   │           └── shapes.txt
│   │
│   └── test/
│
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## ⚙️ Installation and Setup

### Prerequisites

- Java JDK 21
- Git
- Visual Studio Code (recommended)

### Step 1: Clone the Repository

```bash
git clone https://github.com/praveenyadav-bit/BusFinder.git
```

### Step 2: Open the Project

```bash
cd BusFinder
```

### Step 3: Run the Application

For Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

For Linux/macOS:

```bash
./mvnw spring-boot:run
```

### Step 4: Open the Website

Visit:

```text
http://localhost:8080
```

## 📊 Data Source

BusFinder uses static GTFS (General Transit Feed Specification) data provided by the Telangana State Road Transport Corporation (TGSRTC).

**Attribution:** Contains data provided by TGSRTC.

The current GTFS dataset provides static transit information and does not guarantee real-time bus tracking or seat availability.

## 🔮 Future Enhancements

- Integration with AbhiBus and redBus APIs.
- Real-time bus availability.
- Fare comparison across multiple providers.
- Improved destination and stop mapping.
- Direct booking redirection.
- Enhanced search filters.
- Improved user experience and mobile responsiveness.

## 👨‍💻 Developer

**Praveen Pambala**

GitHub: https://github.com/praveenyadav-bit

## 📄 License

This project is developed for learning and application development purposes. Refer to the respective data providers' terms for data usage requirements.
