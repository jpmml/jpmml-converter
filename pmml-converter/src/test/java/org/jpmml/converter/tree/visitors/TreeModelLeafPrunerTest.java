/*
 * Copyright (c) 2021 Villu Ruusmann
 *
 * This file is part of JPMML-Converter
 *
 * JPMML-Converter is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JPMML-Converter is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with JPMML-Converter.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.jpmml.converter.tree.visitors;

import java.util.Arrays;
import java.util.Collections;

import org.dmg.pmml.ComplexScoreDistribution;
import org.dmg.pmml.SimplePredicate;
import org.dmg.pmml.True;
import org.dmg.pmml.tree.ComplexNode;
import org.dmg.pmml.tree.Node;
import org.dmg.pmml.tree.TreeModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class TreeModelLeafPrunerTest extends TreeModelTransformerTest {

	@Test
	public void pruneScore(){
		Node firstGrandchild = createLeaf(3, 2d, new SimplePredicate("y", SimplePredicate.Operator.LESS_OR_EQUAL, 0));
		Node secondGrandchild = createLeaf(4, 2d, new SimplePredicate("y", SimplePredicate.Operator.GREATER_THAN, 0));

		Node firstChild = createBranch(1, 2d, new SimplePredicate("x", SimplePredicate.Operator.LESS_OR_EQUAL, 0), secondGrandchild.getId(), firstGrandchild, secondGrandchild);
		Node secondChild = createLeaf(2, 2d, new SimplePredicate("x", SimplePredicate.Operator.GREATER_THAN, 0));

		Node root = createRoot(0, 2d, firstChild.getId(), firstChild, secondChild);

		TreeModel treeModel = createRegressionTreeModel(TreeModel.MissingValueStrategy.DEFAULT_CHILD, root);

		TreeModelLeafPruner pruner = new TreeModelLeafPruner();

		prune(pruner, treeModel);

		assertNull(root.getDefaultChild());
		assertEquals(2d, root.getScore());
		assertEquals(Collections.emptyList(), root.getNodes());
	}

	@Test
	public void pruneScoreDistribution(){
		Node firstChild = new ComplexNode("yes", new SimplePredicate("x", SimplePredicate.Operator.LESS_OR_EQUAL, 0))
			.setRecordCount(4)
			.addScoreDistributions(new ComplexScoreDistribution("no", 1), new ComplexScoreDistribution("yes", 3));

		Node secondChild = new ComplexNode("yes", new SimplePredicate("x", SimplePredicate.Operator.GREATER_THAN, 0))
			.setRecordCount(8)
			.addScoreDistributions(new ComplexScoreDistribution("no", 2), new ComplexScoreDistribution("yes", 6));

		Node root = new ComplexNode("yes", True.INSTANCE)
			.setRecordCount(12)
			.addScoreDistributions(new ComplexScoreDistribution("no", 3), new ComplexScoreDistribution("yes", 9))
			.addNodes(firstChild, secondChild);

		TreeModel treeModel = createClassificationTreeModel(TreeModel.MissingValueStrategy.NONE, root);

		TreeModelLeafPruner pruner = new TreeModelLeafPruner();

		secondChild.setRecordCount(6);

		prune(pruner, treeModel);

		assertEquals(Arrays.asList(firstChild, secondChild), root.getNodes());

		secondChild.setRecordCount(8);

		prune(pruner, treeModel);

		assertEquals(12, root.getRecordCount());
		assertEquals(Collections.emptyList(), root.getNodes());
	}

	@Test
	public void pruneNoOp(){
		Node firstGrandchild = createLeaf(null, 1d, new SimplePredicate("y", SimplePredicate.Operator.LESS_OR_EQUAL, 0));
		Node secondGrandchild = createLeaf(null, 3d, new SimplePredicate("y", SimplePredicate.Operator.GREATER_THAN, 0));

		Node firstChild = createBranch(null, 2d, new SimplePredicate("x", SimplePredicate.Operator.LESS_OR_EQUAL, 0), null, firstGrandchild, secondGrandchild);
		Node secondChild = createLeaf(null, 2d, new SimplePredicate("x", SimplePredicate.Operator.GREATER_THAN, 0));

		Node root = createRoot(null, 2d, null, firstChild, secondChild);

		TreeModel treeModel = createRegressionTreeModel(TreeModel.MissingValueStrategy.NONE, root);

		TreeModelLeafPruner pruner = new TreeModelLeafPruner();

		prune(pruner, treeModel);

		assertEquals(Arrays.asList(firstChild, secondChild), root.getNodes());
		assertEquals(Arrays.asList(firstGrandchild, secondGrandchild), firstChild.getNodes());
	}

	static
	private void prune(TreeModelLeafPruner pruner, TreeModel treeModel){
		pruner.applyTo(treeModel);
	}
}