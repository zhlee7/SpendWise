# SpendWise – AI Student Financial Survival Assistant

SpendWise is a Java-based personal finance management application designed to help university students manage their finances, develop responsible spending habits and make informed financial decisions.

The application combines transaction tracking, intelligent budgeting, savings management, financial survival prediction and AI-assisted purchase recommendations into a single platform.

Developed as part of the **WIX1002 Fundamentals of Programming** group project at **Universiti Malaya**.

- **Track:** Track 8 – Fintech & Personal Finance
- **Backend:** Java
- **Frontend:** Java Swing
- **Build Tool:** Apache Maven
- **AI Integration:** Google Gemini API

## Main Features

| Feature | Description |
|---|---|
| Financial Dashboard | View current balance, financial summaries, spending distribution and financial survival estimates. |
| Transaction Tracker | Add, edit, delete, search and filter income and expense records. |
| Budget Management | Set monthly budgets, monitor spending, receive budget warnings and automatically carry forward eligible unused budgets. |
| Smart Budget Allocation | Receive recommended budget allocations based on financial information and spending patterns. |
| Savings Management | Set savings goals, track progress and receive practical financial tips. |
| Financial Survival Predictor | Estimate how long available funds can last and calculate recommended daily spending limits. |
| Purchase Advisor | Compare cash payment, saving-first and instalment payment options. |
| Mr. Wise AI Assistant | Receive personalised purchase explanations, spending advice and answers to financial questions. |
| Wishlist Planner | Manage planned purchases and evaluate their affordability. |
| Financial Reports | Generate monthly financial summaries and export reports to text files. |
| Purchase History | Save and review previous purchase analyses. |
| Financial Settings | Configure emergency reserves, savings goals and financial preferences. |

## System Highlights

- Integrated graphical user interface with two themes: Wonderland and Looking Glass.
- Alternative Scanner-based console interface.
- Shared Java backend through `AppContext`.
- Object-oriented programming with inheritance, encapsulation and polymorphism.
- Plain Java arrays and counters for backend object storage.
- Custom exception handling and input validation.
- Persistent text-file storage.
- Online AI integration with automatic offline rule-based fallback.
- Application locking to prevent simultaneous instances from accessing the same working directory.

## Getting Started

### Prerequisites

Make sure the following software is installed:

- Java Development Kit (JDK) 25
- Apache Maven
- Git (optional, for cloning the repository)
- Apache NetBeans (recommended IDE)

Check your Java and Maven versions:

```bash
java -version
javac -version
mvn -version
```

Ensure Maven is configured to use JDK 25.

### Method 1: Run using Apache NetBeans

1. Clone or download this repository.
2. Open Apache NetBeans.
3. Select **File > Open Project**.
4. Select the SpendWise project folder containing `pom.xml`.
5. Ensure the project uses JDK 25.
6. Click **Run Project** or press F6.

The SpendWise graphical user interface will launch by default.

### Method 2: Run using the terminal

Open a terminal in the project root directory, where `pom.xml` is located.

Build the project:

```bash
mvn clean package
```

Launch the graphical user interface:

```bash
java -jar target/SpendWise-1.0-SNAPSHOT.jar
```

Alternatively, explicitly specify GUI mode:

```bash
java -jar target/SpendWise-1.0-SNAPSHOT.jar --gui
```

Launch console mode:

```bash
java -jar target/SpendWise-1.0-SNAPSHOT.jar --console
```

Display the available startup options:

```bash
java -jar target/SpendWise-1.0-SNAPSHOT.jar --help
```

### First-Time Setup

The submitted project already includes sample data in the data folder, so SpendWise opens with example transactions, budgets, settings and wishlist items. Click Enter on the welcome page to start.

When SpendWise starts with no saved data, the welcome page offers two choices: Explore with sample data loads example records, and Start fresh begins with your own financial records. Press Esc or click × to close SpendWise from the welcome page.

## Connecting the AI Assistant

SpendWise integrates the Google Gemini API to power Mr. Wise, the financial AI assistant.

An API key is optional. Without an API key or internet connection, SpendWise can still provide financial recommendations through its built-in offline rule-based advisor.

### Method 1: Connect AI through the application

1. Launch SpendWise.
2. Navigate to **Purchase Advisor**.
3. Click **Connect AI**.
4. Open [Google AI Studio](https://aistudio.google.com/apikey).
5. Sign in with your Google account and create a Gemini API key.
6. Copy and paste the API key into the Connect AI window.
7. Click **Test** to verify the connection.
8. Click **Save and connect**.

Enable **Remember on this device** to save the API key locally in `config.txt`.

If this option is disabled, the key will only be used for the current application session.

To remove the saved API key, click **Change key** followed by **Disconnect**.

### Method 2: Configure AI manually

Locate `config.example.txt` in the project root directory.

Create a copy named `config.txt`:

```bash
cp config.example.txt config.txt
```

Open `config.txt` and replace the placeholder with your own Google Gemini API key.

```properties
GEMINI_API_KEY=YOUR_API_KEY_HERE
GEMINI_MODEL=gemini-3.1-flash-lite
```

Save the file and restart SpendWise.

The `GEMINI_MODEL` setting is optional. The application uses its built-in default model if no model is specified.

Online AI requires an internet connection, a valid API key and an available Gemini model. API usage is subject to Google's eligibility requirements and usage limits.

**Important:** Never upload your actual API key or `config.txt` to GitHub. Only commit `config.example.txt` containing placeholder values.

### Online and Offline AI

| Mode | Description |
|---|---|
| Online AI | Uses Google Gemini to provide additional financial explanations and personalised responses. |
| Offline Advisor | Uses predefined financial rules and Java calculations without requiring an internet connection or API key. |

All financial calculations and affordability evaluations are performed by the Java backend. The AI assistant provides explanations and suggestions based on the calculated results.

When online AI is used, relevant financial summaries and user questions are sent to Google Gemini.

## Project Structure

```text
SpendWise/
├── src/
│   ├── main/
│   │   ├── java/com/spendwise/
│   │   │   ├── ai/
│   │   │   ├── budget/
│   │   │   ├── exception/
│   │   │   ├── gui/
│   │   │   ├── history/
│   │   │   ├── purchase/
│   │   │   ├── report/
│   │   │   ├── storage/
│   │   │   ├── survival/
│   │   │   ├── transaction/
│   │   │   ├── AppContext.java
│   │   │   ├── ApplicationLock.java
│   │   │   ├── ConsoleMenu.java
│   │   │   ├── ConsoleAdvisorMenu.java
│   │   │   ├── ConsoleReportMenu.java
│   │   │   ├── SampleData.java
│   │   │   └── SpendWise.java
│   │   └── resources/
│   │       ├── fonts/
│   │       └── images/
│   └── test/
│       └── java/com/spendwise/
├── data/
├── config.example.txt
├── .gitignore
├── pom.xml
└── README.md
```

## Data Storage

SpendWise stores financial records locally using text files instead of an external database.

| File | Description |
|---|---|
| `data/transactions.txt` | Income and expense records |
| `data/budgets.txt` | Monthly budgets and rollover information |
| `data/settings.txt` | Financial settings and preferences |
| `data/wishlist.txt` | Saved wishlist items |
| `data/purchase_history.txt` | Previous purchase analyses |
| `data/reports/report-YYYY-MM.txt` | Exported monthly financial reports |
| `config.txt` | Optional local Gemini API configuration |

The application creates the necessary data files when saving and reloads saved records when restarted.

The `.spendwise.lock` file is used to prevent multiple application instances from accessing the same working directory simultaneously.

Always launch the application from the same working directory to access the same saved data and AI configuration.

## Testing

The `src/test/java` directory contains test classes and demonstration programs covering transaction management, budget calculations, automatic rollover, financial survival prediction, purchase analysis, wishlist management, AI integration and shared backend functionality.

Test classes containing a `main()` method can be executed individually using Apache NetBeans through **Run File**.

## Technologies Used

- Java SE 25
- Java Swing
- Apache Maven
- Apache NetBeans
- Google Gemini API
- Java File Input/Output
- Git and GitHub

## Academic Purpose

This project was developed for WIX1002 Fundamentals of Programming at the Faculty of Computer Science and Information Technology, Universiti Malaya.

SpendWise demonstrates the practical application of fundamental programming concepts, object-oriented programming, exception handling, arrays, file persistence, GUI development and AI integration.

SpendWise is an educational financial decision-support application and is not intended to replace professional financial advice.
