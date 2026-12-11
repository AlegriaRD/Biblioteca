package com.biblioteca.principal.config;

import com.biblioteca.principal.model.Autor;
import com.biblioteca.principal.model.Libro;
import com.biblioteca.principal.repository.AutorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Carga datos de ejemplo la primera vez que arranca con la base de datos vacía. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final AutorRepository autorRepository;

    public DataSeeder(AutorRepository autorRepository) {
        this.autorRepository = autorRepository;
    }

    @Override
    public void run(String... args) {
        if (autorRepository.count() > 0) {
            return;
        }

        Autor garciaMarquez = new Autor("Gabriel García Márquez", "Colombiana");
        garciaMarquez.addLibro(new Libro("Cien años de soledad", "General", 1967));
        garciaMarquez.addLibro(new Libro("El coronel no tiene quien le escriba", "General", 1961));

        Autor rodari = new Autor("Gianni Rodari", "Italiana");
        rodari.addLibro(new Libro("Cuentos por teléfono", "Infantil", 1962));

        Autor ende = new Autor("Michael Ende", "Alemana");
        ende.addLibro(new Libro("La historia interminable", "Juvenil", 1979));

        Autor rae = new Autor("Real Academia Española", "Española");
        rae.addLibro(new Libro("Diccionario de la lengua española", "Referencia", 2014));

        autorRepository.saveAll(List.of(garciaMarquez, rodari, ende, rae));
    }
}
