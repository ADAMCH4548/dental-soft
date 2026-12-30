package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.dto.clinic.ClinicInfo;
import ma.dentalPro.repository.jdbc.Jdbc;

import java.sql.Connection;
import java.util.Optional;

public class ClinicRepoImpl {
    private final Connection connection;

    public ClinicRepoImpl(Connection connection) { this.connection = connection; }

    public Optional<ClinicInfo> find() {
        return Jdbc.query(connection, rs -> new ClinicInfo(rs.getString(1), rs.getString(2), rs.getString(3)),
                "SELECT name, address, phone FROM clinic_info WHERE id = 1").stream().findFirst();
    }

    public void save(ClinicInfo info) {
        if (find().isPresent()) {
            Jdbc.update(connection, "UPDATE clinic_info SET name = ?, address = ?, phone = ? WHERE id = 1",
                    info.name(), info.address(), info.phone());
        } else {
            Jdbc.update(connection, "INSERT INTO clinic_info (id, name, address, phone) VALUES (1, ?, ?, ?)",
                    info.name(), info.address(), info.phone());
        }
    }
}
