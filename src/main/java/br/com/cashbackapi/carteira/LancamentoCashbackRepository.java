package br.com.cashbackapi.carteira;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LancamentoCashbackRepository extends JpaRepository<LancamentoCashback, UUID> {

}
