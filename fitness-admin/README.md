# Fitness App — Super Admin Panel

Static web panel (no build step) to control the fitness app through Supabase.
Design matches the app: dark `#050C10`, surface `#101A20`, cyan `#00F5EE`.

Files: `index.html`, `styles.css`, `app.js` (Supabase JS via CDN).
Only the **publishable key** is in the code — access is enforced by Supabase
RLS admin policies. Never add the secret / service_role key here.

## One-time setup (Minhaj)

1. **Run the admin schema**
   Supabase Dashboard → **SQL Editor** → paste all of
   `../fitness-supabase/schema-admin.sql` → **Run**.
   (Adds `profiles.is_admin`, `exercises`, `foods`, `app_config`,
   `notifications` tables + admin RLS policies + seed data. Safe to re-run.)

2. **Make yourself admin**
   - Log in to this panel once with your email (OTP code), or use the app.
   - Supabase Dashboard → **Authentication → Users** → copy your user UUID.
   - SQL Editor, run (replace the UUID):
     ```sql
     update public.profiles set is_admin = true where id = '<your user uuid>';
     ```
     If that updates 0 rows, your profile row doesn't exist yet — run first:
     ```sql
     insert into public.profiles (id) values ('<your user uuid>')
     on conflict (id) do nothing;
     ```
     then the update again.
   - Reload the panel. Non-admins only see "Access denied".

3. **Deploy to Vercel** (pick one)
   - **Drag & drop:** vercel.com → Add New → Project → drag this
     `fitness-admin` folder in → Deploy. Framework preset: **Other**.
   - **Git:** push this folder to a GitHub repo, then Vercel → Import repo,
     root directory = this folder, no build command, output = `.`.
   - **CLI:** inside this folder run `npx vercel --prod`.

   No environment variables needed. After deploying, add the panel URL in
   Supabase Dashboard → **Authentication → URL Configuration → Redirect URLs**
   (not strictly required for OTP code login, but good practice).

## What you can control

- **Dashboard** — total users, onboarding completed, workouts/meals last 7 days.
- **Users** — search, view a user's profile + weight/workout/meal logs,
  grant/remove admin, delete profile row.
- **Exercises / Foods** — add, edit, delete content (app reads these tables).
- **App Control** — announcement banner, force-update version,
  maintenance mode (stored in `app_config`; app reads on launch).
- **Notifications** — compose messages; they are stored as **queued**.
  Actual push sending needs FCM setup later — nothing is sent yet.

## Notes / gaps

- Login is email OTP only (same as the app). Google login needs OAuth config.
- Deleting a user removes the profile row, not the Supabase auth account
  (auth user deletion needs the service_role key server-side).
- The Android app still needs to read `exercises` / `foods` / `app_config`
  for content changes to appear in-app.
