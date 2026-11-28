package no.nav.common.types.identer;

public abstract class EksternBrukerId extends Id {

    public enum Type {
        FNR,
        AKTOR_ID,
        NORSK_IDENT
    }

    EksternBrukerId(String id) {
        super(id);
    }

    public Type type() {
        return switch (this) {
            case AktorId ignored -> Type.AKTOR_ID;
            case Fnr ignored -> Type.FNR;
            case NorskIdent ignored -> Type.NORSK_IDENT;
            default -> throw new IllegalStateException("Ukjent EksternBrukerId.Type");
        };
    }
}
