/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.descriptors

import com.starcruisestudios.khaos.test.api.FeatureDefinition
import com.starcruisestudios.khaos.test.junit5.util.childId
import org.junit.platform.engine.TestDescriptor
import java.lang.reflect.InvocationTargetException
import kotlin.reflect.KCallable
import kotlin.reflect.full.createType
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.full.memberProperties

/**
 * Factory used to construct instances of the [KhaosSpecTestDescriptor] class.
 */
internal object KhaosSpecTestDescriptorFactory {
    private const val SPECIFICATION_SEGMENT_TYPE = "specification"

    /**
     * Uses the given [props] to construct a new [KhaosSpecTestDescriptor]
     * instance that is a child of the provided [parent].
     */
    fun build(props: KhaosSpecProps, parent: TestDescriptor): KhaosSpecTestDescriptor {
        val specificationTestId = parent.childId(SPECIFICATION_SEGMENT_TYPE, props.testClass.name)
        val specDescriptor = KhaosSpecTestDescriptor(
            props.testClass,
            props.specificationInstance,
            props.testClass.simpleName,
            specificationTestId)
        specDescriptor.setParent(parent)

        // Discover all properties and functions that return the FeatureDefinition.
        val featureType = FeatureDefinition::class.createType()
        props.specificationInstance::class.memberProperties
            .filter { it.returnType == featureType }
            .forEach { addFeature(it.name, it.getter, props, specDescriptor) }
        props.specificationInstance::class.memberFunctions
            .filter { it.returnType == featureType }
            .forEach { addFeature(it.name, it, props, specDescriptor) }

        return specDescriptor
    }

    private fun addFeature(
        featureName: String,
        definition: KCallable<*>,
        props: KhaosSpecProps,
        specDescriptor: KhaosSpecTestDescriptor
    ) {
        var featureDefinition: FeatureDefinition? = null
        var featureSteps = KhaosFeatureStepDefinition()
        var failure: Throwable? = null
        try {
            featureDefinition = definition.call(props.specificationInstance) as FeatureDefinition
            featureSteps.apply(featureDefinition.buildFeature)
        } catch (@Suppress("TooGenericExceptionCaught") ex: Throwable) {
            // Only this feature is reported as failed. An exception here would
            // stop every specification from running.
            failure = (ex as? InvocationTargetException)?.targetException ?: ex
            featureSteps = KhaosFeatureStepDefinition()
        }

        val featureProps = KhaosFeatureProps(
            featureName,
            featureDefinition?.tags.orEmpty(),
            featureSteps,
            featureDefinition?.sourceLocation,
            definition.name,
            failure
        )
        specDescriptor.addChild(KhaosFeatureTestDescriptorFactory.build(featureProps, specDescriptor))
    }
}
