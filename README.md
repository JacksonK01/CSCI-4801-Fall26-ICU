# I-C-U Offline Exam Verification Terminal (v0.5 CLI)

## About the Project
**I-C-U** is an offline, air-gapped exam verification terminal prototype designed to authenticate student identities during in-person exams without relying on external network connections or cloud services. Built as a lightweight, CLI-driven Java application backed by an embedded SQLite database, this v0.5 prototype implements the core end-to-end intake workflow:

- **Offline Roster Ingestion:** Imports course rosters (`roster.csv`) and reference photos from a local ZIP bundle into SQLite.
- **Universal Single-Attribute Lookup:** Looks up students via keyboard using any single identifier (Student ID, First Name, Last Name, or Email) with multi-candidate disambiguation for shared attributes.
- **Image Similarity Verification:** Evaluates a provided live-capture test image against the student's stored reference image using a configurable similarity threshold (`0.75`).
- **Manual Override & Audit Logging:** Requires a mandatory justification reason when an operator overrides a flagged submission, recording a full session audit trail.
- **OCS Evidence Export:** Packages flagged and overridden submissions along with evidence images into a timestamped ZIP archive for review by the Office of Community Standards (OCS).

## Prerequisites
- Java 17 or 21 (LTS)
- Apache Maven 3.9+ (or IntelliJ IDEA / VS Code Java Pack)

## Quick Start
1. Open the `icu-v05-cli-student` folder in IntelliJ IDEA (as a Maven project) or run via terminal:
   ```bash
   mvn compile
   ```
2. Run `edu.icu.SetupSampleData` to generate `sample_usb/roster.zip` and `sample_captures/` test files:
   ```bash
   mvn exec:java -Dexec.mainClass="edu.icu.SetupSampleData"
   ```
3. Run `edu.icu.Main` to launch the interactive CLI terminal:
   ```bash
   mvn exec:java -Dexec.mainClass="edu.icu.Main"
   ```
4. See `TESTING_GUIDE.md` for instructions on testing workflows and writing bug reports.
