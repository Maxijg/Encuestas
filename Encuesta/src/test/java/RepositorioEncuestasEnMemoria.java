import org.modelo.Encuesta;
import org.persistencia.RepositorioEncuestas;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Repositorio en memoria para testear el servicio y la API sin base de datos. */
class RepositorioEncuestasEnMemoria implements RepositorioEncuestas {

    private final Map<UUID, Encuesta> encuestas = new ConcurrentHashMap<>();

    @Override
    public void guardar(Encuesta encuesta) {
        encuestas.put(encuesta.id(), encuesta);
    }

    @Override
    public Optional<Encuesta> buscarPorId(UUID id) {
        return Optional.ofNullable(encuestas.get(id));
    }

    @Override
    public Optional<Encuesta> buscarPorSlug(String slug) {
        return encuestas.values().stream().filter(e -> e.slug().equals(slug)).findFirst();
    }

    @Override
    public List<Encuesta> listar() {
        return encuestas.values().stream().sorted(Comparator.comparing(Encuesta::creadaEn).reversed()).toList();
    }
}
