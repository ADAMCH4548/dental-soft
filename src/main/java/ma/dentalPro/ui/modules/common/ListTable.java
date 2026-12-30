package ma.dentalPro.ui.modules.common;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

/** A themed table showing one object per row. */
public class ListTable<T> extends DynamicDataTable {

    public record Column<T>(String title, Function<T, Object> value) {}

    private final Model<T> model;

    @SafeVarargs
    public ListTable(Column<T>... columns) {
        this(new Model<>(List.of(columns)));
    }

    private ListTable(Model<T> model) {
        super(model);
        this.model = model;
    }

    public void setRows(List<T> rows) {
        model.rows = new ArrayList<>(rows);
        model.fireTableDataChanged();
    }

    public int getRowTotal() { return model.rows.size(); }

    public T selected() {
        var row = selectedModelRow();
        return row < 0 ? null : model.rows.get(row);
    }

    /** The selected row, or an explanatory error. */
    public T require() {
        var item = selected();
        if (item == null) {
            throw new ma.dentalPro.service.shared.exception.BusinessRuleException(
                    "Sélectionnez d'abord une ligne du tableau.");
        }
        return item;
    }

    private static final class Model<T> extends AbstractTableModel {
        private final List<Column<T>> columns;
        private List<T> rows = new ArrayList<>();

        Model(List<Column<T>> columns) { this.columns = columns; }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.size(); }
        @Override public String getColumnName(int c) { return columns.get(c).title(); }
        @Override public Object getValueAt(int r, int c) { return columns.get(c).value().apply(rows.get(r)); }
    }
}
