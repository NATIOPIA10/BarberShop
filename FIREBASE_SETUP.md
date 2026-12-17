# Firebase setup (free Spark plan only: never click "Upgrade")

1. **Create the project** at console.firebase.google.com (Google Analytics is optional; skip it).
2. **Register two Android apps** in the same project:
   - `com.natiopia.queue.customer` -> download `google-services.json` into `customer-app/`
   - `com.natiopia.queue.barber`   -> download `google-services.json` into `barber-app/`
   (Optional now, needed later for App Check: add your debug SHA-1 from `./gradlew signingReport`.)
3. **Authentication -> Sign-in method:** enable **Email/Password** and **Anonymous**.
4. **Authentication -> Users -> Add user:** create the barber's account (email + strong password). Copy his **User UID**.
5. **Firestore Database -> Create database:** production mode; pick the nearest available region (it cannot be changed later).
6. **Create two documents by hand in the console** (the console bypasses security rules):
   - `config/barber` with field `uid` (string) = the barber's UID from step 4
   - `shop/main` with fields: `name`, `phone`, `address` (strings), `slotStepMin` = 15, `bookingWindowDays` = 7,
     `cancelCutoffMin` = 60, `isOpen` = true, `queuePaused` = false
7. **Firestore -> Rules:** paste the contents of `firebase/firestore.rules` and **Publish**.
8. **Do not enable Firebase Storage** (style photos are stored inside Firestore documents).
9. **Indexes:** when a query needs a composite index, Logcat prints a link; open it and click Create.
10. Watch **Usage** in the Firestore tab occasionally to stay within the free quota.

## Open the project
Android Studio -> Open -> select the `BarberShop` folder -> let Gradle sync. Run `customer-app` or `barber-app` from the run-configuration dropdown. Run the unit tests with `./gradlew :core:test`.
