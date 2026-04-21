# STEP-BY-STEP TESTING GUIDE

## Pre-Test Checklist

Before you test, complete these steps:

### ✅ Step 1: Build the App
```bash
cd /path/to/SmartInternship2
./gradlew clean build
./gradlew installDebug
```

**Expected Result:** Build completes successfully, no errors

### ✅ Step 2: Verify Firebase Setup
1. Open [Firebase Console](https://console.firebase.google.com)
2. Select your SmartInternship project
3. Go to Firestore Database
4. Verify these collections exist (create if missing):
   - `jobs` (empty is OK)
   - `users` (will auto-populate)
   - `students` (will auto-populate)
   - `recruiters` (optional, can be empty)

### ✅ Step 3: Verify Firestore Rules
1. Firebase Console > Firestore > Rules tab
2. Paste the "Development" or "Production" rules from `FIRESTORE_SETUP.md`
3. Click "Publish"

**Minimum Rule Needed:**
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

### ✅ Step 4: Prepare Test Accounts
Create or have ready:
- **Recruiter Email:** recruiter.test@example.com (or any)
- **Recruiter Password:** Test@123 (or any 6+ char)
- **Student Email:** student.test@example.com (different from recruiter)
- **Student Password:** Test@123

---

## TEST SCENARIO 1: Profile Shows Real Data

### Test Steps
1. **Launch App** on your device/emulator
   - Should see splash screen → Role Selection screen

2. **Sign Up as Student**
   - Click "Sign Up" or navigate if using existing account
   - Email: student.test@example.com
   - Password: Test@123
   - Full Name: Test Student (optional)
   - Click "Sign Up"
   - **Expected:** Navigation to Student Dashboard

3. **Navigate to Profile**
   - Bottom navigation → Profile icon
   - **Expected:** Profile screen opens (should not crash)

4. **Verify Real Data Shows**
   - Should see heading: "Profile"
   - Should see subtitle: "Manage your student details and settings"
   - Should see cards:
     - Personal Info card (Name, Email, Status)
     - Preferences card (College, Skills)
     - Resume & Portfolio card (Resume, Portfolio)
   - **Expected:** Name and Email fields show the logged-in student data

5. **Check Firestore Verification**
   - Firebase Console > Firestore > Collections
   - Check `students` collection
   - Should have document with ID = student UID
   - **Expected:** See student document with fullName, email fields

### ✅ Pass Criteria
- [ ] Profile tab opens without crash
- [ ] Student name shows correctly
- [ ] Student email shows correctly
- [ ] College/Skills show (even if "Not specified")
- [ ] Resume/Portfolio show (even if "Not uploaded")
- [ ] Firestore has student document with correct UID

### ❌ Fail Criteria
- App crashes when opening Profile
- Data shows as placeholder/generic text
- Student document doesn't appear in Firestore
- Fields are blank or show errors

---

## TEST SCENARIO 2: Recruiter Posts Job → Student Sees It

### Part A: Recruiter Posts a Job

1. **Log Out from Student Account**
   - Profile > Logout button
   - **Expected:** Returns to Role Selection, back button doesn't return to dashboard

2. **Sign Up as Recruiter**
   - Role Selection > Recruiter
   - Sign In/Up with recruiter.test@example.com
   - **Expected:** Recruiter Dashboard opens

3. **Verify Recruiter Dashboard**
   - Should show 3 cards:
     - Total Jobs: 0
     - Active Jobs: 0
     - Total Applicants: 0
   - Should have "Manage Jobs" section and button

4. **Post a Test Job**
   - Bottom Navigation > Find "Post Job" tab (or similar)
   - Click "Post Job"
   - Fill form:
     - Company: "TestCorp"
     - Title: "Android Intern"
     - Description: "Test job for testing"
     - Location: "Remote"
     - Type: "internship"
     - Mode: "remote"
     - Salary: "₹15,000"
     - Skills: "Kotlin, Firebase"
   - Click "Select Deadline" and pick any future date
   - Click "Post Job"
   - **Expected:** Toast "Job posted successfully"

5. **Verify in Firestore**
   - Firebase Console > Firestore > Collections > jobs
   - Should see new document
   - Check fields:
     - status: "active" ✅
     - companyName: "TestCorp" ✅
     - title: "Android Intern" ✅
     - recruiterId: [recruiter UID] ✅
   - **Expected:** Job document exists with status="active"

6. **Verify Dashboard Updated**
   - Return to Recruiter Dashboard
   - Check Total Jobs count
   - **Expected:** Now shows "1" instead of "0"

### Part B: Student Sees the Posted Job

1. **Log Out Recruiter, Log In as Student**
   - Recruiter Profile > Logout
   - Role Selection > Student
   - Log in with student.test@example.com
   - **Expected:** Student Dashboard opens

2. **Navigate to Browse Jobs**
   - Bottom Navigation > Jobs (or Browse Jobs tab)
   - **Expected:** Browse Jobs screen opens

3. **Verify Job List**
   - Should see search bar with "Search jobs" placeholder
   - **Expected:** See the job card posted by recruiter
   - **Expected:** Card shows:
     - Title: "Android Intern"
     - Company: "TestCorp"
     - Location: "Remote"
     - Salary: "₹15,000"
     - Type & Mode chip: "internship • remote"

4. **Empty State Test**
   - In search bar, type: "XYZ123NOTEXIST"
   - Click Search button
   - **Expected:** Message "No jobs found for the current search."

5. **Clear Search**
   - Clear search field or type empty
   - Click Search
   - **Expected:** Job list returns, shows TestCorp job again

### ✅ Pass Criteria
- [ ] Recruiter can post job successfully
- [ ] Toast "Job posted successfully" appears
- [ ] Job appears in Firestore with status="active"
- [ ] Student sees posted job in Browse Jobs screen
- [ ] Job card shows correct data
- [ ] Empty state message shows for no results
- [ ] Search works correctly

### ❌ Fail Criteria
- Job post fails (error toast)
- Job doesn't appear in Firestore
- Student can't see job in Browse Jobs
- Data in card is wrong or blank
- Crash when browsing jobs

---

## TEST SCENARIO 3: Student Dashboard Shows Real Data

### Test Steps
1. **Student Logged In** (from previous test)
   - Bottom Navigation > Home/Dashboard
   - **Expected:** Student Dashboard opens

2. **Verify Dashboard Layout**
   - Should see heading: "Welcome, Student"
   - Should see subtitle: "Track your internship journey in one place"
   - Should see 3 metric cards:
     - Total: [count] (total applications)
     - Active: [count] (active status applications)
     - Pending: [count] (pending status applications)
   - Should see "Next Steps" section
   - Should see "View Applications" button

3. **Verify Metrics**
   - **Expected:** All counts are numbers (0 if no applications yet)
   - **Expected:** Not showing errors or placeholder text

4. **Click "View Applications"**
   - Should navigate to Applications/My Applications screen
   - **Expected:** Opens without crash

### ✅ Pass Criteria
- [ ] Dashboard loads with proper layout
- [ ] 3 metric cards visible with numbers
- [ ] Heading and subtitle display correctly
- [ ] No crashes or errors

### ❌ Fail Criteria
- Dashboard doesn't load
- Metrics show placeholder or error text
- Cards not visible
- Crash when clicking View Applications

---

## TEST SCENARIO 4: Logout Works Properly

### Test Steps
1. **Student Logged In**
   - Go to Profile tab
   - Click "Logout" button

2. **Verify Logout Flow**
   - **Expected:** Navigates to Auth/Role Selection screen
   - **Expected:** No error or crash

3. **Press Back Button**
   - From Role Selection, press device back button
   - **Expected:** App CLOSES or goes to home
   - **Expected:** Does NOT return to student dashboard
   - This means back stack was properly cleared

4. **Same for Recruiter**
   - Log in as recruiter again
   - Go to Profile
   - Click Logout
   - **Expected:** Same behavior - back button doesn't return to recruiter dashboard

### ✅ Pass Criteria
- [ ] Logout navigates to Auth screen
- [ ] Back button doesn't return to dashboard
- [ ] No crashes

### ❌ Fail Criteria
- Logout crashes
- Pressing back returns to dashboard (flag not set correctly)

---

## TEST SCENARIO 5: All Student Screens Load

### Test Steps
1. **Login as Student**
2. **Test Each Tab**
   - Home/Dashboard → Should load, show metrics
   - Browse Jobs → Should load, show search + job list or "No jobs"
   - Applications → Should load, show empty state if none
   - Analytics → Should load, show 3 metrics + progress bar
   - Profile → Should load, show user data

**Expected:** No crashes on any screen, proper layout on all

### ✅ Pass Criteria
- [ ] All 5 tabs open without crash
- [ ] Each shows proper layout (not blank)
- [ ] Proper styling with cards and colors

### ❌ Fail Criteria
- Any screen crashes
- Screens show only blank white area
- UI elements are not visible

---

## TEST SCENARIO 6: All Recruiter Screens Load

### Test Steps
1. **Login as Recruiter**
2. **Test Each Tab**
   - Home/Dashboard → Should load, show 3 metrics + Manage Jobs section
   - Post Job → Should load, show form
   - Manage Jobs → Should load
   - Applicants → Should load
   - Profile → Should load, show recruiter data

**Expected:** No crashes, proper layout

### ✅ Pass Criteria
- [ ] All recruiter tabs open
- [ ] Dashboard shows 3 metric cards
- [ ] Post Job form shows in card sections
- [ ] No crashes

---

## TEST SCENARIO 7: Data Persistence

### Test Steps
1. **Student Logs In**
2. **Navigate to Profile** → See name, email
3. **Force Stop App**
   - Settings > Apps > SmartInternship > Force Stop
4. **Reopen App**
5. **Should Still Be Logged In**
   - Should see Student Dashboard (not Auth screen)
   - Navigate to Profile → Data still shows

**Expected:** Session persists, data loads from Firestore

### ✅ Pass Criteria
- [ ] Still logged in after force stop
- [ ] Profile data reloads correctly

---

## TEST SCENARIO 8: Error Handling

### Test Steps

**Test 8A: No Internet**
1. Turn off WiFi + Mobile Data
2. Open Browse Jobs
3. **Expected:** Either empty list or "No jobs found" (not crash)

**Test 8B: Firestore Rules Block**
1. Change Firestore rules to deny all access
2. Login and try to browse jobs
3. **Expected:** Empty list or error toast (not crash)

**Test 8C: Missing Student Profile**
1. Manually delete student document from Firestore
2. Login and go to Profile
3. **Expected:** Shows fallback strings like "No name provided", "Not specified" (not crash)

### ✅ Pass Criteria
- [ ] No crashes in any error scenario
- [ ] Graceful fallback to empty or default strings

---

## Quick Verification Checklist

Before declaring success, verify ALL of these:

### Build & Deploy
- [ ] `./gradlew clean build` completes
- [ ] `./gradlew installDebug` completes
- [ ] App installs and launches

### Student Path
- [ ] Student signup works
- [ ] Student profile shows real name/email
- [ ] Student can browse jobs
- [ ] Student can see recruiter-posted jobs
- [ ] Dashboard shows metrics
- [ ] Logout works and clears back stack

### Recruiter Path
- [ ] Recruiter signup works
- [ ] Recruiter can post job
- [ ] Job appears in Firestore with status="active"
- [ ] Recruiter dashboard updates with job count
- [ ] Recruiter profile shows real data
- [ ] Logout works and clears back stack

### UI Quality
- [ ] All screens have cards and proper spacing
- [ ] Colors are blue/white/consistent
- [ ] No huge empty blank areas
- [ ] Text is readable
- [ ] Bottom navigation is clean

### Error Handling
- [ ] No crashes when offline
- [ ] No crashes with Firestore errors
- [ ] No crashes with missing data

### Firestore
- [ ] students collection has student docs
- [ ] recruiters collection has recruiter docs
- [ ] jobs collection has posted jobs with status="active"
- [ ] applications collection works (when applied)

---

## Debugging Commands

If something doesn't work, use these commands:

```bash
# Clear app data (start fresh)
adb shell pm clear com.example.smart_internship

# Watch Firestore errors
adb logcat | grep Firestore

# Watch all SmartInternship logs
adb logcat | grep SmartInternship

# Restart app
adb shell am start -n com.example.smart_internship/.ui.splash.SplashActivity

# Clear Logcat between tests
adb logcat -c
```

---

## Final Sign-Off

Once all scenarios pass:

✅ **App is working correctly**
✅ **Ready for development of next features**
✅ **Recruiter-student connection verified**
✅ **UI is polished and modern**
✅ **Profiles show real data**
✅ **Logout flows properly**

**You can proceed to:**
1. Implement Edit Profile functionality
2. Add resume file upload (if needed)
3. Test applicant flow
4. Polish manage jobs screen
5. Deploy to production

---

## Support

If any test fails, check:
1. **Build errors?** → Run `./gradlew clean build`
2. **Firestore issues?** → Check Firebase Console for rules and documents
3. **Data not showing?** → Verify Firestore collection names match code
4. **Crashes?** → Check Logcat for exceptions
5. **UI looks wrong?** → Rebuild and reinstall with `./gradlew installDebug`

Good luck with testing! 🚀

