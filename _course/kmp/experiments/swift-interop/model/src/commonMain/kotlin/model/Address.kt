package model

// Lives in a separate module that :shared depends on but does NOT export to Swift.
class Address(val street: String)
