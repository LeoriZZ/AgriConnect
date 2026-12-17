# AgriConnect 2.0 Git workflow

Keep AgriConnect 1.0 on `main` and AgriConnect 2.0 on `v2`. Never merge
`v2` into `main`, push to `main` from this workflow, or change the existing
production Vercel project. Any future 2.0 deployment must use a separate
deployment target and configuration. A branch backup does not authorize deployment.

After each successfully implemented and tested 2.0 phase, complete these steps.

1. Confirm the current branch is `v2` and `origin` is LeoriZZ/AgriConnect on
   GitHub. Review the working tree, untracked files, staged changes and outgoing
   history. Preserve unrelated or unfinished work.
2. Review the regression, security, browser and build results for the phase.
   Resolve failures before treating the phase as complete.
3. Scan all outgoing commits and candidate files for credentials, sensitive data,
   environment files, keys, database dumps and local artifacts. Inspect screenshots
   and examples. Keep real credentials and generated accounts out of Git. If a
   secret is found, stop the push and report the affected location without its value.
4. Stage only reviewed phase files. Check the staged diff and run
   `git diff --cached --check`. Commit with a meaningful summary. Preserve
   existing phase commits and avoid empty commits.
5. Push the completed phase using `git push -u origin refs/heads/v2:refs/heads/v2`.
   Never force-push or push all branches. If the remote has diverged, preserve
   both histories and resolve the discrepancy before proceeding.
6. Verify the remote `v2` hash matches the local tip and confirm `main` remains
   untouched. Report the phase commit, test results, scan outcome, push status
   and any remaining working-tree changes.
