import com.chesspvp.core.LangKeys;

/** Prints every table-derived language key, one per line (used by tools/check_assets.py). */
public class DumpKeys {
    public static void main(String[] args) {
        LangKeys.dynamicKeys().forEach(System.out::println);
    }
}
