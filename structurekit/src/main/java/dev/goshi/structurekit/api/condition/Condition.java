package dev.goshi.structurekit.api.condition;

@FunctionalInterface
public interface Condition {
	boolean test(ConditionContext ctx);

	default String describe() {
		return "custom";
	}

	default Condition and(Condition other) {
		return Conditions.allOf(this, other);
	}

	default Condition or(Condition other) {
		return Conditions.anyOf(this, other);
	}

	default Condition negate() {
		return Conditions.not(this);
	}
}
