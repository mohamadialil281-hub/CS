package com.example.multipixelclicker

data class Sensor(val id: Int, val x: Int, val y: Int, val clickX: Int, val clickY: Int, val targetColor: Int, val tolerance: Int = 24)
