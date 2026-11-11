/*
 * Copyright (c) 2026 Villu Ruusmann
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

import java.util.List;
import java.util.Objects;

import org.dmg.pmml.MiningFunction;
import org.dmg.pmml.Score;
import org.dmg.pmml.ScoreDistribution;
import org.dmg.pmml.tree.Node;
import org.dmg.pmml.tree.TreeModel;
import org.jpmml.model.ReflectionUtil;

public class TreeModelLeafPruner extends TreeModelTransformer {

	public TreeModelLeafPruner(){
	}

	public TreeModelLeafPruner(MiningFunction miningFunction){
		super(miningFunction);
	}

	@Override
	public void exitNode(Node node){

		if(node.hasNodes()){
			List<Node> children = node.getNodes();

			if(isRedundant(node, children)){
				clearDefaultChild(node);

				children.clear();
			}
		}
	}

	private boolean isRedundant(Node parentNode, List<Node> nodes){
		Object parentScore = parentNode.getScore();

		if(parentScore == null){
			return false;
		}

		TreeModel treeModel = getParentTreeModel();

		MiningFunction miningFunction = treeModel.requireMiningFunction();

		for(Node node : nodes){
			Object score = node.getScore();

			checkEmbeddedModel(node);

			if(node.hasNodes()){
				return false;
			} // End if

			if(!Objects.equals(score, parentScore)){
				return false;
			} // End if

			switch(miningFunction){
				case CLASSIFICATION:
					if(!hasSameScoreDistributions(parentNode, node)){
						return false;
					}
					break;
				case REGRESSION:
					if(!hasSameScores(parentNode, node)){
						return false;
					}
					break;
				default:
					throw new IllegalArgumentException();
			}
		}

		return true;
	}

	static
	private boolean hasSameScores(Node parentNode, Node node){

		if(!parentNode.hasScores()){
			return !node.hasScores();
		} // End if

		if(!node.hasScores()){
			return false;
		}

		List<Score> scores = node.requireScores();
		List<Score> parentScores = parentNode.requireScores();

		if(scores.size() != parentScores.size()){
			return false;
		}

		for(int i = 0; i < scores.size(); i++){
			Score score = scores.get(i);
			Score parentScore = parentScores.get(i);

			if(!hasSameScore(parentScore, score)){
				return false;
			}
		}

		return true;
	}

	static
	private boolean hasSameScore(Score parentScore, Score score){
		return ReflectionUtil.equals(score, parentScore);
	}

	static
	private boolean hasSameScoreDistributions(Node parentNode, Node node){

		if(!parentNode.hasScoreDistributions()){
			return !node.hasScoreDistributions();
		} // End if

		if(!node.hasScoreDistributions()){
			return false;
		}

		Number recordCount = node.getRecordCount();
		Number parentRecordCount = parentNode.getRecordCount();

		if(recordCount == null){
			return false;
		} // End if

		if(parentRecordCount == null){
			return false;
		}

		List<ScoreDistribution> scoreDistributions = node.requireScoreDistributions();
		List<ScoreDistribution> parentScoreDistributions = parentNode.requireScoreDistributions();

		if(scoreDistributions.size() != parentScoreDistributions.size()){
			return false;
		}

		for(int i = 0; i < scoreDistributions.size(); i++){
			ScoreDistribution scoreDistribution = scoreDistributions.get(i);
			ScoreDistribution parentScoreDistribution = parentScoreDistributions.get(i);

			if(!hasSameScoreDistribution(parentRecordCount, parentScoreDistribution, recordCount, scoreDistribution)){
				return false;
			}
		}

		return true;
	}

	static
	private boolean hasSameScoreDistribution(Number parentRecordCount, ScoreDistribution parentScoreDistribution, Number recordCount, ScoreDistribution scoreDistribution){
		String targetField = scoreDistribution.getTargetField();
		String parentTargetField = parentScoreDistribution.getTargetField();

		if(!Objects.equals(targetField, parentTargetField)){
			return false;
		}

		Object value = scoreDistribution.requireValue();
		Object parentValue = parentScoreDistribution.requireValue();

		if(!Objects.equals(value, parentValue)){
			return false;
		}

		Number scoreRecordCount = scoreDistribution.requireRecordCount();
		Number parentScoreRecordCount = parentScoreDistribution.requireRecordCount();

		double probability = scoreRecordCount.doubleValue() / recordCount.doubleValue();
		double parentProbability = parentScoreRecordCount.doubleValue() / parentRecordCount.doubleValue();

		return (probability == parentProbability);
	}
}