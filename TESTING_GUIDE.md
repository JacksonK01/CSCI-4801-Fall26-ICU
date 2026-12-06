# Student Guide: Running I-C-U (v0.5) & Capturing Bug Reports

## 1. Environment Setup
1. **Install Prerequisites:** Ensure you have **Java 17 or 21 (LTS)** and an IDE (such as **IntelliJ IDEA Community Edition** or **VS Code** with the Java Extension Pack) installed.
2. **Extract & Open Project:** Unzip the provided archive and open the project folder in your IDE as a **Maven** project. Allow Maven a few seconds to download the `sqlite-jdbc` dependency.
3. **Verify JDK Version:** Ensure your IDE's Project SDK and Maven Runner JRE are both set to **Java 17** or **21**.

---

## 2. Generating Test Data & Launching the App
1. **Generate Sample Files:** Locate and run `src/main/java/edu/icu/SetupSampleData.java` (`SetupSampleData.main()`).
   - This creates `sample_usb/roster.zip` (containing `roster.csv` and reference photos) and `sample_captures/` (containing matching and mismatch test JPEGs).
2. **Start the Terminal Application:** Run `src/main/java/edu/icu/Main.java` (`Main.main()`).
   - Interact with the application directly in your IDE's **Run / Terminal** console by typing menu numbers (`1`–`5`) and pressing `Enter`.

---

## 3. Core Workflows to Test
Use the provided **System Requirements Specification (EARS)** as your oracle of expected behavior. Thoroughly test both normal paths and edge cases across all five system functions:

1. **Offline Roster Ingestion (Menu Option `1`):**
   - Import `sample_usb/roster.zip`.
   
2. **Universal Single-Attribute Lookup & Disambiguation (Menu Option `2`):**
   - Search using different single attributes: Student ID , First Name , Last Name , or Email.
   
3. **Image Similarity Matching & Threshold (Menu Option `2`):**

4. **Manual Override & Session Logging (Menu Options `2` & `3`):**

5. **OCS Evidence Package Export (Menu Option `4`):**
   - Export flagged/overridden records.

---

## 4. How to Capture & Submit Bug Reports
For every defect you uncover where the system's actual behavior violates the **System Specification** or causes data loss/corruption, submit a structured bug report containing:

- **Bug ID & Title:** Clear, concise summary.
- **Traced Requirement ID:** The specific EARS requirement violated.
- **Severity:** `Critical` (crash / data loss), `Major` (broken core requirement), or `Minor` (cosmetic / edge-case formatting).
- **Environment:** OS, JDK version, and IDE used.
- **Preconditions:** Initial state required before running the test (e.g., `sample_usb/roster.zip` imported into a fresh `icu.db`).
- **Steps to Reproduce:** Exact, numbered keyboard inputs from launch to failure so a grader can reproduce the bug 100% of the time.
- **Expected Result:** What the system *should* do according to the specification.
- **Actual Result:** What the system *actually* did (include exact console output, stack traces, or snippets of corrupted CSV/DB records).

---

*Tip for Resetting State Between Tests:* Delete `icu.db` and the `icu_data/` folder in your project root whenever you want to restart with a clean database.
