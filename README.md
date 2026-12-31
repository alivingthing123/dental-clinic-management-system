# Combined Dental Clinic

One application combines the Han Thae patient, appointment, queue and account system with DCM consultations, medical records, prescriptions, treatments, medicines and invoices.

## Start

Java 21 or later is required. Double-click `start.cmd`, then open **http://localhost:8081**. The backend serves the compiled frontend, so Node and MySQL are not needed for this option.

On the first visit, create your administrator. Add doctors and receptionists in **Team & access**. Each person signs in with their own account. There is no separate DCM role selector or second login.

The launcher uses a persistent local H2 database in `data/`. Restarting the app preserves these records. Close the terminal with Ctrl+C to stop it. Only run one instance against this local data folder.

## Workflow

1. Admin creates staff accounts, treatments and medicines.
2. Admin or receptionist registers a patient, books an appointment, confirms it and checks the patient into the queue.
3. The assigned doctor signs in, starts the consultation, opens **Write clinical notes**, and saves diagnoses, treatments and prescriptions.
4. The doctor can browse **Medical records** and the patient's history. Doctors can view only their own clinical records.
5. Admin creates an invoice using the same patient, optional medical record and catalog prices.

Username edits, admin password resets and account deletion are included. Used medicines and treatments cannot be deleted. Patients and appointments with clinical or billing history are protected.

## Existing data and MySQL

The original project folders and databases have not been modified or merged. The local launcher starts with a separate empty database. It never copies patients, staff or clinical records from the old databases.

To use MySQL instead, set `DB_URL`, `DB_USER` and `DB_PASSWORD` in the terminal and run `start-mysql.cmd`. The default URL is `jdbc:mysql://localhost:3306/dental_combined_db?createDatabaseIfNotExist=true`. Hibernate creates or updates the combined schema in the selected database.

Migrating both original databases requires mapping patient, staff and appointment IDs before importing clinical records. Do not copy tables between them without reconciling those relationships. No automatic data migration is included.

## Screenshots & ER Diagram

![Dashboard](docs/screenshots/dashboard.png)
![Queue](docs/screenshots/queue.png)
![ER Diagram](docs/screenshots/er-diagram.png)
![Invoices](docs/screenshots/invoices.png)
## Source

```text
backend/       Spring Boot API, shared authentication and clinical modules
frontend/      React app with one navigation and role-based pages
data/          Local data, created when start.cmd runs
start.cmd      Run the packaged app with persistent local storage
start-mysql.cmd Run the packaged app using configured MySQL
build.cmd      Rebuild frontend, run checks and package the backend
```

For frontend development, run `npm ci` and `npm run dev` in `frontend/`. Vite proxies `/api` to port 8081. Start the backend separately with `start.cmd`.

For backend development, run `mvnw.cmd test` or `mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local` inside `backend/`. Tests use the `test` profile and an isolated in-memory H2 database.

`build.cmd` rebuilds the UI, includes it in the backend JAR, and runs backend tests. The executable is `backend/target/dental-clinic-0.0.1-SNAPSHOT.jar`.

Browser tests are in `frontend/e2e/`. Run them only against a fresh isolated test backend. Set `E2E_BASE_URL` to that server's URL, then run `npm run test:e2e`. The full workflow test creates fictional staff and patients and expects an empty database.
