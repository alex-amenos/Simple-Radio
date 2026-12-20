# Github

## Github repository

- [Simple Radio repository](https://github.com/alex-amenos/Simple-Radio)

## Workflows

- `android_ci.yml`: CI checks for the project.
- `android_build.yml`: builds and signs the release app. On pushes it also uploads the R8 `mapping.txt` of the build (artifact `R8 mapping <sha>`), needed to read the stack traces of crash reports. The repository variable `CRASH_REPORT_EMAIL` sets the address of the "send by email" option of the crash report dialog.
- `trivy_scan.yml`: security scan with Trivy.

## Used Github actions

- [Sign Android Release Action](https://github.com/marketplace/actions/sign-android-release#sign-android-release-action)
