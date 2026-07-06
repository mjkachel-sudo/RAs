# TEW Risk Assessment — Android MVP

Native Android source code for an offline risk-assessment app based on **HE301-F4 Issue 4 (May 2026)**.

## Included in v0.1

- Offline draft risk assessments stored locally on the device.
- Manual RA number entry only at the finalisation stage, after checking the RA register.
- Assessment details, people/approvers, review dates and a repeatable hazard table.
- Automatic Severity × Likelihood ratings from 1–6, both before and after additional actions.
- Risk bands matching the supplied form:
  - 1–6: Insignificant
  - 7–12: Low
  - 13–29: Medium
  - 30–35: High
  - 36: Critical
  - A warning when an initial rating above 12 has no additional action.
- Built-in editable hazard library. Categories, hazards, default risk text, people at risk, controls, ratings and additional actions can be created or edited inside the app.
- Seed library with the categories developed so far: Presses, Lathes, Ovens, Shotblasters, Two-Roll Mills, Air Benches and CNCs.
- One-off custom hazards for an individual RA without adding them to the reusable library.
- Optional finger-drawn electronic signatures. Blank signature fields remain available for normal print-and-sign use.
- PDF export with a cover page and continued risk-table pages following the structure of HE301-F4.
- Editable Word-compatible **RTF** export. It is deliberately RTF rather than native `.docx` in this initial version; Microsoft Word opens, edits and saves it normally.

## Not in v0.1

- SharePoint / Teams / Microsoft 365 synchronisation.
- Multi-user accounts, approvals or role permissions.
- Automatic register numbering.
- Native `.docx` export.
- Cloud backup or cross-device synchronisation.

## Important use note

This app is a drafting and document-generation aid. The HSE Officer must still confirm that the selected hazards, controls, ratings and actions are correct for the actual machine, task and location before issuing an RA.

## Project layout

- `app/` — Android app source.
- `reference_template/` — unmodified reference copy of the supplied HE301-F4 form.
- `app/src/main/res/drawable/trelleborg_logo.jpg` — logo extracted from the supplied template for PDF generation.

## Opening and building in Android Studio

1. Install the current Android Studio on a Windows PC.
2. Extract this folder somewhere outside OneDrive if possible, for example `C:\AndroidProjects\TEW_Risk_Assessment_Android`.
3. In Android Studio choose **File → Open** and select this folder.
4. Let Android Studio download the required Android and Gradle dependencies on first sync.
5. Connect an Android phone with USB debugging enabled, or create an emulator.
6. Use **Run ▶** to install the debug app.
7. To create a shareable APK, choose **Build → Build APK(s)**. The debug APK is normally placed under `app\build\outputs\apk\debug\`.

### If Android Studio reports that the Gradle wrapper JAR is missing

The project contains the wrapper settings but not a binary `gradle-wrapper.jar`. This sandbox does not include the Android/Gradle toolchain needed to generate it. In the Android Studio terminal, with Gradle installed or available through your organisation's development tooling, run:

```text
gradle wrapper --gradle-version 8.7
```

Then sync the project again. Android Studio will download the declared dependencies during the first successful sync.

## Recommended next development pass

1. Add the next equipment categories and their hazards as work proceeds.
2. Replace the generic default text in library entries with reviewed, machine-specific risks and controls.
3. Test the PDF against several real RAs, especially long controls/actions and multi-page assessments.
4. Add native `.docx` output only if the RTF workflow proves insufficient.
5. Decide whether SharePoint export/synchronisation is worth the extra complexity after the offline version has been used for a while.
