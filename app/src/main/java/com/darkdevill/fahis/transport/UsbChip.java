package com.darkdevill.fahis.transport;

/**
 * What kind of USB serial adapter a device is, from its vendor and product id.
 *
 * The cheap ELM327 cables are not one thing. Some present themselves as a
 * standard CDC-ACM modem, which Android can drive with no special knowledge;
 * others are CH340, CP2102 or FTDI chips, and each of those needs its own
 * initialisation sequence before it will pass a byte. This class only names them,
 * so the app can say what it found instead of failing silently.
 */
public final class UsbChip {

    public enum Kind {
        CDC_ACM("a standard USB serial device"),
        CH340("a CH340 chip"),
        CP210X("a CP2102 chip"),
        FTDI("an FTDI chip"),
        PL2303("a PL2303 chip"),
        UNKNOWN("an unrecognised USB device");

        public final String description;

        Kind(String description) {
            this.description = description;
        }
    }

    private UsbChip() {
    }

    public static Kind identify(int vendorId, int productId) {
        switch (vendorId) {
            case 0x1A86:
                return Kind.CH340;
            case 0x10C4:
                return Kind.CP210X;
            case 0x0403:
                return Kind.FTDI;
            case 0x067B:
                return Kind.PL2303;
            default:
                return Kind.UNKNOWN;
        }
    }

    /** True when this interface is the standard USB serial class Android can drive. */
    public static boolean isStandardSerial(int interfaceClass) {
        return interfaceClass == 2;
    }

    /**
     * True when this app can actually talk to the device today. The other chips are
     * named but refused, which is better than opening them and reading nothing.
     */
    public static boolean isSupported(Kind kind, int interfaceClass) {
        return kind == Kind.UNKNOWN && isStandardSerial(interfaceClass)
                || kind == Kind.CDC_ACM && isStandardSerial(interfaceClass);
    }
}
