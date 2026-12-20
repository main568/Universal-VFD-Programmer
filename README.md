# Universal VFD Programmer (Android starter project)

This is a **starter source project**, not a finished universal manufacturer programmer and not a prebuilt APK.

## What it currently does
- Android USB-host device scan and USB permission request.
- Opens supported USB-to-serial adapters using usb-serial-for-android.
- Sends generic Modbus RTU function 03 (Read Holding Registers) and function 06 (Write Single Register).
- Shows raw TX/RX frames in a communication log.
- Includes selectable brand labels as placeholders.

## Important compatibility limits
1. The pictured USB-A to Micro-USB cable is only a cable. It does not convert USB to RS-485.
2. A drive's Micro-USB service port may use a manufacturer-specific USB protocol rather than Modbus RTU or USB serial. This app cannot automatically program such a port.
3. Brand names in the profile selector are placeholders. No manufacturer parameter map is included. Do not assume register 0 is a valid parameter.
4. Before using a direct phone-to-drive cable, confirm from the exact drive manual that the port supports Android/USB host access and identify the protocol.
5. Do not write registers until the exact model's communication manual, address map, scaling, data type and safety restrictions have been verified. Never test writes on an operating crane or loaded hoist.

## Build
Open this folder in Android Studio (Giraffe or newer), allow Gradle sync, then Build > Build APK(s).
Requires internet during first Gradle sync to download Android Gradle Plugin and the USB serial library.
Phone must support USB host/OTG. Android 6.0+ is targeted.

## Next engineering work
- Add exact USB vendor/product IDs and protocol drivers per drive model.
- Add manufacturer-specific parameter databases from official manuals.
- Add validated scaling, signed/unsigned and multi-register data types.
- Add backup/restore with model/firmware identification and safety confirmation.
- Test on each exact drive hardware revision before enabling writes.
