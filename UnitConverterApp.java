import java.io.*;
import java.util.*;

// ===========================
// 1. Custom Exceptions
// ===========================
class IncompatibleUnitException extends Exception {
    public IncompatibleUnitException(String message) {
        super(message);
    }
}

class ParseException extends Exception {
    public ParseException(String message) {
        super(message);
    }
}

// ===========================
// 2. Data Structures
// ===========================
class UnitDefinition {
    String name;
    String dimensionType; // e.g., "Length", "Mass"
    double factorToBase;

    public UnitDefinition(String name, String dimensionType, double factor) {
        this.name = name;
        this.dimensionType = dimensionType;
        this.factorToBase = factor;
    }
}

// ===========================
// 3. Dimensional Checker (Modified)
// ===========================
class DimensionalChecker {
    public void validate(UnitDefinition from, UnitDefinition to) throws IncompatibleUnitException {
        // Check if dimension types match (ignoring case)
        if (!from.dimensionType.equalsIgnoreCase(to.dimensionType)) {
            // SPECIFIC REQUIREMENT: Error message stating dimensions are wrong and identifying them
            throw new IncompatibleUnitException(
                "Dimension is wrong! " + 
                from.name + " is " + from.dimensionType + ", but " + 
                to.name + " is " + to.dimensionType + "."
            );
        }
    }
}

// ===========================
// 4. Interpreter Pattern (Parser)
// ===========================
interface Expression {
    boolean interpret(String context);
}

class UnitExpression implements Expression {
    private Map<String, UnitDefinition> units;

    public UnitExpression(Map<String, UnitDefinition> units) {
        this.units = units;
    }

    @Override
    public boolean interpret(String unitSymbol) {
        return units.containsKey(unitSymbol);
    }
}

class UnitParser {
    private Stack<String> unitStack = new Stack<>();
    private Map<String, UnitDefinition> unitMap;

    public UnitParser(Map<String, UnitDefinition> unitMap) {
        this.unitMap = unitMap;
    }

    public UnitDefinition parseAndValidate(String token) throws ParseException {
        unitStack.push(token);
        String currentUnit = unitStack.pop();
        
        Expression validator = new UnitExpression(unitMap);
        if (!validator.interpret(currentUnit)) {
            throw new ParseException("Unknown unit: " + currentUnit);
        }
        
        return unitMap.get(currentUnit);
    }
}

// ===========================
// 5. Strategy Pattern (Converter)
// ===========================
interface Converter {
    double convert(double value, UnitDefinition from, UnitDefinition to);
}

class StandardConverter implements Converter {
    @Override
    public double convert(double value, UnitDefinition from, UnitDefinition to) {
        return (value * from.factorToBase) / to.factorToBase;
    }
}

class ConverterContext {
    private Map<String, Converter> strategies = new HashMap<>();
    private DimensionalChecker dimChecker; 

    public ConverterContext() {
        this.dimChecker = new DimensionalChecker(); // Initialize Checker
        
        // Re-use standard logic for basic dimensions
        strategies.put("Length", new StandardConverter());
        strategies.put("Mass", new StandardConverter());
        strategies.put("Time", new StandardConverter());
    }

    public double executeStrategy(double value, UnitDefinition from, UnitDefinition to) 
            throws IncompatibleUnitException {
        
        // 1. Check Dimensions First
        dimChecker.validate(from, to);

        // 2. Run Conversion
        Converter strategy = strategies.getOrDefault(from.dimensionType, new StandardConverter());
        return strategy.convert(value, from, to);
    }
}

// ===========================
// 6. Main Application
// ===========================
public class UnitConverterApp {

    private static Map<String, UnitDefinition> unitMap = new HashMap<>();

    public static void main(String[] args) {
        // Pre-load units for testing
        initializeDefaultUnits();
        
        Scanner scanner = new Scanner(System.in);
        UnitParser parser = new UnitParser(unitMap);
        ConverterContext converterContext = new ConverterContext();

        System.out.println("=== Unit Converter ===");
        System.out.println("Try: 'convert 100 km m' (Works)");
        System.out.println("Try: 'convert 10 km kg' (Will fail with dimension error)");

        while (true) {
            System.out.print("\nCommand> ");
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) break;

            String[] parts = input.split("\\s+");
            if (parts.length != 4 || !parts[0].equalsIgnoreCase("convert")) {
                System.out.println("Usage: convert <amount> <from_unit> <to_unit>");
                continue;
            }

            try {
                double amount = Double.parseDouble(parts[1]);
                String fromStr = parts[2];
                String toStr = parts[3];

                UnitDefinition fromUnit = parser.parseAndValidate(fromStr);
                UnitDefinition toUnit = parser.parseAndValidate(toStr);

                double result = converterContext.executeStrategy(amount, fromUnit, toUnit);

                System.out.printf("Result: %.4f %s = %.4f %s%n", amount, fromStr, result, toStr);


            } catch (IncompatibleUnitException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (ParseException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        scanner.close();
    }

    private static void initializeDefaultUnits() {
        unitMap.put("m", new UnitDefinition("m", "Length", 1.0));
        unitMap.put("km", new UnitDefinition("km", "Length", 1000.0));
        unitMap.put("kg", new UnitDefinition("kg", "Mass", 1000.0));
        unitMap.put("g", new UnitDefinition("g", "Mass", 1.0));
        unitMap.put("s", new UnitDefinition("s", "Time", 1.0));
        unitMap.put("min",new UnitDefinition("min","Time",60));
        unitMap.put("hrs",new UnitDefinition("hrs","Time",3600));
    }
}