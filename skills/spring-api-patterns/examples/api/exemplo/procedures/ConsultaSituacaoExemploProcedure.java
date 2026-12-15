package api.exemplo.procedures;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.Map;
import javax.sql.DataSource;
import lib.exemplo.vo.SituacaoExemploVO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Component;

/**
 * Wrapper for the {@code SCHEMA_EXEMPLO.P_CONSULTA_SITUACAO_EXEMPLO} procedure.
 *
 * <p>Isolates JDBC: the service calls {@link #executar(Long)} and gets a typed VO back, without knowing
 * parameter names or SQL types.</p>
 */
@Component
@RequiredArgsConstructor
public class ConsultaSituacaoExemploProcedure {

    private final DataSource dataSource;

    public SituacaoExemploVO executar(Long idExemplo) {
        MapSqlParameterSource parametros = new MapSqlParameterSource();
        parametros.addValue("p_id_exemplo", idExemplo);

        Map<String, Object> resultado = prepararChamada().execute(parametros);

        return converterResultado(idExemplo, resultado);
    }

    private SimpleJdbcCall prepararChamada() {
        return new SimpleJdbcCall(dataSource)
            .withSchemaName("SCHEMA_EXEMPLO")
            .withProcedureName("P_CONSULTA_SITUACAO_EXEMPLO")
            .withoutProcedureColumnMetaDataAccess()
            .declareParameters(
                new SqlParameter("p_id_exemplo", Types.NUMERIC),
                new SqlOutParameter("p_situacao", Types.VARCHAR),
                new SqlOutParameter("p_data_atualizacao", Types.VARCHAR),
                new SqlOutParameter("p_quantidade_itens", Types.NUMERIC)
            );
    }

    private SituacaoExemploVO converterResultado(Long idExemplo, Map<String, Object> resultado) {
        BigDecimal quantidadeItens = (BigDecimal) resultado.get("p_quantidade_itens");
        return new SituacaoExemploVO(
            idExemplo,
            (String) resultado.get("p_situacao"),
            (String) resultado.get("p_data_atualizacao"),
            quantidadeItens != null ? quantidadeItens.intValue() : 0
        );
    }
}
