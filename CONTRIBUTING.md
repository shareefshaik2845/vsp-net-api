# Contributing to VSP Nest API

## Branch Naming

```
feat/description    → new features     (e.g. feat/booking-cancel-reason)
fix/description     → bug fixes        (e.g. fix/date-validation)
refactor/description → code cleanup    (e.g. refactor/auth-service)
chore/description   → tooling/deps     (e.g. chore/upgrade-spring-boot)
```

## Workflow

```mermaid
gitGraph
   commit id: "main"
   branch feat/booking-cancel-reason
   checkout feat/booking-cancel-reason
   commit id: "implement API"
   commit id: "add tests"
   checkout main
   merge feat/booking-cancel-reason tag: "PR #12"
```

### Daily Steps

```bash
# 1. Start a feature
git checkout main
git pull origin main
git checkout -b feat/your-feature-name

# 2. Work & commit
git add -A
git commit -m "feat: short description of change"

# 3. Sync with main (do this daily)
git fetch origin
git rebase origin/main
# If conflicts: fix files → git add -A → git rebase --continue

# 4. Push & create PR
git push -u origin feat/your-feature-name
```

### After PR is merged

```bash
git checkout main
git pull origin main
git branch -d feat/your-feature-name
git push origin --delete feat/your-feature-name
```

## PR Rules

| Rule | Description |
|---|---|
| **1 review required** | Every PR needs at least 1 approval |
| **Small PRs** | Max 300 lines changed. Split large features |
| **Descriptive title** | `feat: add cancel reason to booking API` not `fix stuff` |
| **Description template** | What changed + Why + How to test |
| **No direct pushes to main** | Protected branch — only via PR |
| **Cross-repo features** | Link backend PR ↔ frontend PR in description |

## Commit Message Format

```
type: short description

- bullet point details if needed
```

**Types:** `feat`, `fix`, `refactor`, `chore`, `docs`, `test`

## Code Review Checklist

- [ ] Does it compile? (`mvn compile`)
- [ ] Do tests pass? (`mvn test`)
- [ ] No debug logs/print statements left behind
- [ ] Follows existing patterns (same package structure, same naming)
- [ ] API changes documented in spec docs

---

## Cross-Repo Examples

These two projects work together. **Backend (API) is always built first**, then Frontend (UI) consumes it.

### Example 1: Booking Cancellation with Reason

**Goal:** Customer adds a reason when cancelling a booking. Backend stores it, frontend shows a dropdown.

| Step | Repo | Branch | Action |
|---|---|---|---|
| 1 | `vsp-net-api` | `feat/booking-cancel-reason` | Add `cancelReason` field to cancel endpoint |
| 2 | `vsp-net-api` | — | PR merged to `main` |
| 3 | `vsp-net` | `feat/booking-cancel-ui` | Add cancel reason dropdown + API integration |
| 4 | `vsp-net` | — | PR merged to `main` |

```bash
# === BACKEND (Step 1-2) ===
cd D:\VSP\vsp-net-api
git checkout main && git pull origin main
git checkout -b feat/booking-cancel-reason

# Edit: CancelBookingRequest.java → add cancelReason field
# Edit: BookingService.java → save the reason
# Edit: BookingController.java → accept new field

git add -A
git commit -m "feat: add cancelReason to booking cancellation API"
git push -u origin feat/booking-cancel-reason
# → Open PR at github.com/shareefshaik2845/vsp-net-api/pulls
# → PR title: "feat: add cancelReason to booking cancellation API"
# → After review, merge to main

# === FRONTEND (Step 3-4, after backend PR is merged) ===
cd D:\VSP\vsp-net
git checkout main && git pull origin main
git checkout -b feat/booking-cancel-ui

# Edit: customer_view.dart → add cancel reason dropdown
# Edit: customer_repository.dart → pass cancelReason to API

git add -A
git commit -m "feat: add cancel reason dropdown in booking UI"
git push -u origin feat/booking-cancel-ui
# → Open PR at github.com/shareefshaik2845/vsp-net/pulls
# → PR title: "feat: add cancel reason dropdown in booking UI"
# → Description: "Depends on vsp-net-api#12"
# → After review, merge to main
```

### After both PRs are merged

```bash
# === BACKEND ===
cd D:\VSP\vsp-net-api
git checkout main
git pull origin main          # get latest merged code
git branch -d feat/booking-cancel-reason   # delete local branch
# Remote branch is auto-deleted via GitHub PR settings

# === FRONTEND ===
cd D:\VSP\vsp-net
git checkout main
git pull origin main          # get latest merged code
git branch -d feat/booking-cancel-ui       # delete local branch
```

---

## Resolving Merge Conflicts

Conflicts happen when two branches change the same file. Here's how to handle them.

### During rebase (daily sync)

```bash
git fetch origin
git rebase origin/main
# If conflict:
#   Git shows: CONFLICT in filename.java
#   Both versions are marked in the file:
#     <<<<<<< HEAD       ← your changes
#     =======           
#     >>>>>>> origin/main ← incoming changes from main

# 1. Open the file in your editor
# 2. Keep what you need, delete what you don't, remove markers
# 3. Save the file

git add -A
git rebase --continue
# Write a commit message or keep the default → save & exit
```

### During merge (less common)

```bash
git merge origin/main
# If conflict: same markers appear in the file

# Fix the file, then:
git add -A
git commit
```

### Rules for resolving

| Situation | What to do |
|---|---|
| Both added new code in different places | Accept both — markers won't appear |
| Your branch renamed a method, main didn't | Keep your version (you know the new API) |
| Main fixed a bug in the same line | Keep main's version (it's likely the fix) |
| Not sure | Ask the person who wrote the conflicting code |

### Prevent conflicts

- **Sync daily**: `git fetch origin && git rebase origin/main` every morning
- **Small PRs**: Less code = less chance of overlapping changes
- **Communicate**: Tell the team when you're working on shared files
