package br.com.cashbackapi.carteira;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarteiraRepository extends JpaRepository<Carteira, UUID> {

}
