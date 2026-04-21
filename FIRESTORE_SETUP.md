# FIRESTORE STRUCTURE & SETUP GUIDE

## Required Collections & Documents

### 1. Collection: `jobs`
**Purpose:** All job postings by recruiters

**Document Structure:**
```
jobs/
  ├── job_id_1 (auto-generated on post)
  │   ├── jobId: "job_id_1"
  │   ├── recruiterId: "recruiter_uid_123"
  │   ├── companyName: "TechCorp"
  │   ├── title: "Android Developer Intern"
  │   ├── description: "We are looking for..."
  │   ├── location: "Bangalore, India"
  │   ├── type: "internship"
  │   ├── mode: "remote"
  │   ├── stipendOrSalary: "₹10,000/month"
  │   ├── skillsRequired: ["Kotlin", "Firebase", "Android"]
  │   ├── applicationDeadline: 1712534400000 (Long milliseconds)
  │   ├── postedAt: 1712449200000 (Long milliseconds)
  │   ├── status: "active" (or "closed")
  │   ├── applicantsCount: 5
  │   └── companyLogoUrl: "https://..."
  │
  └── job_id_2
      └── (similar structure)
```

**Important Fields:**
- `status` must be exactly `"active"` (lowercase) for students to see
- `jobId` must match the document ID
- `recruiterId` must be the recruiter's Firebase UID
- `postedAt` must be in milliseconds (System.currentTimeMillis())

---

### 2. Collection: `students`
**Purpose:** Student profile information

**Document Structure:**
```
students/
  ├── student_uid_1 (document ID = student's Firebase UID)
  │   ├── studentId: "student_uid_1"
  │   ├── fullName: "Arjun Sharma"
  │   ├── email: "arjun@example.com"
  │   ├── collegeName: "IIT Delhi"
  │   ├── degree: "B.Tech Computer Science"
  │   ├── semester: "6th"
  │   ├── location: "Delhi"
  │   ├── skills: ["Kotlin", "Firebase", "REST APIs", "SQL"]
  │   ├── resumeUrl: "https://drive.google.com/..." (or local URI)
  │   ├── portfolioUrl: "https://portfolio.com"
  │   ├── activelyLooking: true
  │   ├── appliedCount: 5
  │   ├── interviewCount: 2
  │   └── offerCount: 1
  │
  └── student_uid_2
      └── (similar structure)
```

**Important Fields:**
- Document ID MUST equal the student's Firebase UID
- `studentId` field should also match the UID
- `skills` is a List of strings (comma-separated or array)
- `resumeUrl` can be:
  - Google Drive sharing link
  - Firebase Storage download URL
  - Any HTTPS URL to resume
  - Or empty string if not uploaded

---

### 3. Collection: `users`
**Purpose:** Base user info with role assignment (auto-created on signup)

**Document Structure:**
```
users/
  ├── user_uid_1 (auto-created by AuthRepository on signup)
  │   ├── userId: "user_uid_1"
  │   ├── role: "STUDENT" (or "RECRUITER")
  │   ├── fullName: "Arjun Sharma"
  │   ├── email: "arjun@example.com"
  │
  └── user_uid_2
      └── (similar structure)
```

**Important Fields:**
- `role` must be exactly `"STUDENT"` or `"RECRUITER"` (uppercase)
- Auto-created in AuthRepository.signUp()
- Used by SplashActivity to route to correct dashboard

---

### 4. Collection: `recruiters` (Optional but recommended)
**Purpose:** Recruiter-specific profile information

**Document Structure:**
```
recruiters/
  ├── recruiter_uid_1 (document ID = recruiter's Firebase UID)
  │   ├── recruiterId: "recruiter_uid_1"
  │   ├── fullName: "Priya Verma"
  │   ├── email: "priya@techcorp.com"
  │   ├── companyName: "TechCorp India"
  │   ├── designation: "HR Manager"
  │   ├── companyLocation: "Bangalore"
  │   └── companyLogoUrl: "https://..."
  │
  └── recruiter_uid_2
      └── (similar structure)
```

**Important Fields:**
- Document ID = recruiter's Firebase UID
- Created manually or by extended signup flow

---

### 5. Collection: `applications`
**Purpose:** Job applications by students (already implemented)

**Document Structure:**
```
applications/
  ├── app_id_1
  │   ├── applicationId: "app_id_1"
  │   ├── jobId: "job_id_1"
  │   ├── studentId: "student_uid_1"
  │   ├── recruiterId: "recruiter_uid_1"
  │   ├── studentName: "Arjun Sharma"
  │   ├── studentEmail: "arjun@example.com"
  │   ├── studentResumeUrl: "https://..."
  │   ├── jobTitle: "Android Developer Intern"
  │   ├── companyName: "TechCorp"
  │   ├── currentStage: "APPLIED" | "IN_REVIEW" | "SHORTLISTED" | "INTERVIEW_SCHEDULED" | "INTERVIEWING" | "OFFER_RELEASED" | "REJECTED" | "CLOSED"
  │   ├── status: "pending" | "active" | "offered" | "rejected"
  │   ├── appliedAt: 1712449200000
  │   ├── interviewDate: null (or timestamp when scheduled)
  │   └── recruiterNote: ""
  │
  └── app_id_2
      └── (similar structure)
```

---

## Firestore Rules Setup

### Option 1: Permissive Rules (Development)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Allow all reads and writes if authenticated
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

### Option 2: Role-Based Rules (Production)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // Jobs collection
    match /jobs/{document=**} {
      // Recruiters can post jobs
      allow write: if request.auth != null && 
                   get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == "RECRUITER";
      // Everyone can read active jobs
      allow read: if request.auth != null;
    }
    
    // Student profiles
    match /students/{userId} {
      // Users can only access their own profile
      allow read, write: if request.auth.uid == userId;
    }
    
    // Recruiter profiles
    match /recruiters/{userId} {
      allow read, write: if request.auth.uid == userId;
    }
    
    // Base users collection
    match /users/{userId} {
      // Users can read their own user doc
      allow read: if request.auth.uid == userId;
      // Users can only write their own user doc
      allow write: if request.auth.uid == userId;
    }
    
    // Applications
    match /applications/{appId} {
      // Students can read/write their own applications
      allow read: if request.auth.uid == resource.data.studentId;
      allow write: if request.auth.uid == resource.data.studentId;
      // Recruiters can read applications for their jobs
      allow read: if request.auth.uid == resource.data.recruiterId;
      // Recruiters can update stages in their applications
      allow update: if request.auth.uid == resource.data.recruiterId;
    }
  }
}
```

---

## Manual Setup Steps

### Step 1: Create Collections in Firestore
1. Open Firebase Console > Select Your Project
2. Go to Firestore Database
3. Click "Create Collection"
4. Create collections:
   - `jobs`
   - `users`
   - `students`
   - `recruiters`
   - `applications`
   - (others as needed: notifications, etc.)

### Step 2: Update Firestore Rules
1. Go to Firestore > Rules tab
2. Copy the rules from "Option 2: Role-Based Rules" above
3. Click "Publish"

### Step 3: Enable Authentication Methods
1. Go to Firebase Console > Authentication
2. Enable: Email/Password
3. Enable: Google Sign-In (if using OAuth)

### Step 4: Test Data (Optional)
Create a test document in `jobs` collection:
```json
{
  "jobId": "test_job_1",
  "recruiterId": "test_recruiter_123",
  "companyName": "Test Company",
  "title": "Test Intern Position",
  "description": "This is a test job",
  "location": "Test City",
  "type": "internship",
  "mode": "remote",
  "stipendOrSalary": "₹15,000/month",
  "skillsRequired": ["Kotlin", "Firebase"],
  "applicationDeadline": 1735689600000,
  "postedAt": 1712449200000,
  "status": "active",
  "applicantsCount": 0,
  "companyLogoUrl": ""
}
```

---

## Data Flow Verification

### When Recruiter Posts a Job:
```
1. PostJobFragment → RecruiterJobsViewModel.postJob()
   ↓
2. JobRepository.postJob(job)
   ↓
3. firestore.collection("jobs").document().set(job)
   ↓
4. FIRESTORE: Document created in "jobs" collection with status="active"
   ↓
5. PostState LiveData updated → Toast "Job posted"
   ↓
6. RecruiterDashboard observes jobs → Total Jobs count updates
```

### When Student Browses Jobs:
```
1. BrowseJobsFragment → StudentJobsViewModel.observeJobs()
   ↓
2. JobRepository.observeActiveJobs()
   ↓
3. firestore.collection("jobs")
     .whereEqualTo("status", "active")
     .addSnapshotListener()
   ↓
4. FIRESTORE: Query returns all documents where status=="active"
   ↓
5. JobAdapter.submitList(jobs) → RecyclerView displays jobs
   ↓
6. Student sees recruiter's posted jobs
```

---

## Troubleshooting Job Visibility

### Problem: Student cannot see recruiter-posted jobs

**Check 1: Firestore Rules**
```
Firebase Console > Firestore > Rules
Look for: allow read: if request.auth != null;
If missing, students cannot read jobs!
```

**Check 2: Job Status**
```
Firebase Console > Firestore > jobs collection
Verify: status field = "active" (lowercase, exact match)
If status="Active" or "ACTIVE", student query will fail
```

**Check 3: Job Document Exists**
```
After recruiter posts:
1. Don't just trust the toast
2. Go to Firestore Console > jobs collection
3. Should see new document with ID = jobId
4. Check that status="active"
```

**Check 4: Query Logs**
```
In BrowseJobsFragment.kt, add logging:
viewModel.observeJobs()
Log.d("JobQuery", "Observing active jobs...")

viewModel.jobs.observe(viewLifecycleOwner) {
    Log.d("JobQuery", "Received ${it.size} jobs")
    adapter.submitList(it)
}
```

**Check 5: Adapter Submission**
```
Make sure adapter is properly submitted:
adapter.submitList(jobs)  // Must call this
adapter.notifyDataSetChanged()  // Or this
```

---

## Sample Firebase Initialization (Already in Code)

```kotlin
// From ServiceLocator.kt
private val firestore = FirebaseFirestore.getInstance()
private val auth = FirebaseAuth.getInstance()

// JobRepository uses these correctly:
fun observeActiveJobs(query: String = ""): Flow<List<Job>> = callbackFlow {
    val listener = firestore.collection("jobs")
        .whereEqualTo("status", "active")  // ← Correct
        .addSnapshotListener { snapshot, error ->
            val jobs = snapshot?.documents?.mapNotNull { 
                it.toObject(Job::class.java)  // ← Firestore auto-deserialization
            }
            trySend(jobs)
        }
    awaitClose { listener.remove() }
}
```

This is already correct in the codebase. The issue is likely Firestore rules or the job document not being in Firestore at all.

---

## Summary

1. ✅ Code structure is correct (same collection, same query)
2. ⚠️ Verify Firestore collections exist and have documents
3. ⚠️ Verify Firestore rules allow reads from "jobs" collection
4. ⚠️ Verify job status = "active" (exact lowercase)
5. ✅ App logic is ready to work end-to-end

Once Firestore is set up correctly, recruiter-posted jobs will immediately appear to students.

