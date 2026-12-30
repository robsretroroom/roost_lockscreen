# Ideas

## Open

- Once after a reboot the G2's buttons did nothing in any app. Not reproduced. Waiting for the log from the device, copied before the next restart.
- The kit puts Back and Next at the bottom of the setup on a phone held upright, though the guide wants them under the step: `FireSetupSpec.ONE_LINE` (440) is
  narrower than such a phone is in Roost's units (466). Told to Paul, for the guide chat. The picture `setup3_phone` shows it.

## For the next rc (only on Paul's word "start")

- **A new chat can take over this app without a handover.** Two short files on `firelight-kit`, nothing goes to `main` for it before the full 0.3.0:
  - `CLAUDE.md`, one page at most, how we work. Keep what stands there. At the top: to take over, read this file, then `docs/STATUS.md`, then wait for Paul. What
    the app is, the work branch and `main`, where what is in the code, how to run the tests; how a test version is built and released, step by step, and that "start"
    means build, test and release it as a pre-release when every test ran and passed and only the expected pictures changed; when to stop and report first (backups,
    restoring, saves, deleting or moving files, data that could get lost); a full release and `main` only on Paul's word; what he reports or wishes goes on the
    list until "start"; the report has ten lines at most (version, tests, changed pictures and why, what only he can try).
  - `docs/STATUS.md`, one page: the newest test version with commit and kit, the list for the next one, open faults, what only Paul can try, what we decided
    against and why, what comes later, and Paul's decisions that stand neither in the guide nor in the code. This file here moves into it and goes. It changes
    with every version and every decision; what is done goes out. Nothing copied from the guide, only pointed to. The repo is public: nothing private.
  - Take small things from the whole chat too; what isn't certain any more goes in as a question for Paul.
  - A new chat is told: "Work on the branch `firelight-kit`, read `CLAUDE.md` and `docs/STATUS.md` there, then wait for me."
  - Roost has no `docs/FIRELIGHT-MOVE.md`, so nothing to clear away.

## Later

- A backup of the settings in the Hearth folder, as in the other apps, without the combination.
